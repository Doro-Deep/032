package com.dataplatform.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dataplatform.common.Result;
import com.dataplatform.entity.DiffReport;
import com.dataplatform.mapper.DiffReportMapper;
import com.dataplatform.service.DiffCompareService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * 数据差异对比控制器
 * 提供数据差异对比、报告查询、导出等接口
 * 
 * 权限说明：
 * - hasAuthority("ROLE_SUPER_ADMIN"): 超级管理员
 * - hasAuthority("ROLE_ADMIN"): 管理员
 * 
 * 注意：使用 hasAuthority 而非 hasRole，避免前缀混淆问题
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Api(tags = "数据差异对比")
@RestController
@RequestMapping("/diff")
public class DiffCompareController {

    @Autowired
    private DiffCompareService diffCompareService;

    @Autowired
    private DiffReportMapper diffReportMapper;

    /**
     * 执行数据差异对比
     */
    @ApiOperation("执行数据差异对比")
    @PostMapping("/compare")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DiffReport> compare(@RequestBody DiffCompareService.DiffCompareRequest request) {
        log.info("执行数据差异对比");
        
        // 参数校验下沉到Service层
        try {
            DiffReport report = diffCompareService.compare(request);
            return Result.success("对比完成", report);
        } catch (Exception e) {
            log.error("数据对比失败: {}", e.getMessage(), e);
            return Result.error("对比失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询对比报告列表
     * 修复：使用 Objects.nonNull(status) 代替 status != null，明确语义
     */
    @ApiOperation("分页查询对比报告列表")
    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Page<DiffReport>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("任务名称") @RequestParam(required = false) String taskName,
            @ApiParam("状态") @RequestParam(required = false) Integer status) {
        
        Page<DiffReport> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<DiffReport> wrapper = new LambdaQueryWrapper<>();
        
        // 使用 StrUtil.isNotBlank 检查字符串
        wrapper.like(StrUtil.isNotBlank(taskName), DiffReport::getTaskName, taskName);
        
        // 使用 Objects.nonNull 明确检查非空，避免 status=0 被误判的问题
        // 虽然 Integer 类型的 status=0 不是 null，但使用 Objects.nonNull 更清晰
        wrapper.eq(Objects.nonNull(status), DiffReport::getStatus, status);
        
        wrapper.orderByDesc(DiffReport::getCreateTime);
        
        Page<DiffReport> result = diffReportMapper.selectPage(page, wrapper);
        
        return Result.success(result);
    }

    /**
     * 根据ID查询报告详情
     */
    @ApiOperation("查询报告详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DiffReport> getById(@PathVariable Long id) {
        // 参数校验
        if (id == null) {
            return Result.error("报告ID不能为空");
        }
        
        // 存在性检查
        DiffReport report = diffReportMapper.selectById(id);
        if (report == null) {
            return Result.error("报告不存在");
        }
        
        return Result.success(report);
    }

    /**
     * 根据报告编号查询报告
     */
    @ApiOperation("根据报告编号查询报告")
    @GetMapping("/report/{reportNo}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DiffReport> getByReportNo(@PathVariable String reportNo) {
        if (StrUtil.isBlank(reportNo)) {
            return Result.error("报告编号不能为空");
        }
        
        DiffReport report = diffReportMapper.selectByReportNo(reportNo);
        if (report == null) {
            return Result.error("报告不存在");
        }
        
        return Result.success(report);
    }

    /**
     * 导出差异报告
     * 修复：返回文件流供前端下载，而非仅返回文件路径
     */
    @ApiOperation("导出差异报告")
    @GetMapping("/{id}/export")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public void export(
            @PathVariable Long id,
            @ApiParam("导出格式：1-Excel，2-CSV，3-JSON") @RequestParam(defaultValue = "1") Integer format,
            HttpServletResponse response) {
        
        log.info("导出差异报告: {}, 格式: {}", id, format);
        
        try {
            // 1. 存在性检查
            DiffReport report = diffReportMapper.selectById(id);
            if (report == null) {
                writeErrorResponse(response, "报告不存在");
                return;
            }
            
            // 2. 执行导出
            String filePath = diffCompareService.exportReport(id, format);
            
            // 3. 检查文件是否存在
            File file = new File(filePath);
            if (!file.exists()) {
                writeErrorResponse(response, "导出文件不存在");
                return;
            }
            
            // 4. 设置响应头
            String fileName = file.getName();
            response.setContentType(getContentType(format));
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()));
            response.setHeader(HttpHeaders.CONTENT_LENGTH, String.valueOf(file.length()));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            response.setHeader(HttpHeaders.PRAGMA, "no-cache");
            response.setHeader(HttpHeaders.EXPIRES, "0");
            
            // 5. 写入文件流
            FileUtil.writeToStream(file, response.getOutputStream());
            response.getOutputStream().flush();
            
            log.info("导出报告成功: {}", filePath);
            
        } catch (Exception e) {
            log.error("导出报告失败: {}", e.getMessage(), e);
            try {
                writeErrorResponse(response, "导出失败: " + e.getMessage());
            } catch (IOException ex) {
                log.error("写入错误响应失败: {}", ex.getMessage());
            }
        }
    }

    /**
     * 删除报告
     * 修复：增加存在性检查、权限检查（下沉到Service）、无引用检查
     */
    @ApiOperation("删除报告")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除差异报告: {}", id);
        
        // 1. 参数校验
        if (id == null) {
            return Result.error("报告ID不能为空");
        }
        
        // 2. 存在性检查（下沉到Service，这里也做一次快速检查）
        DiffReport report = diffReportMapper.selectById(id);
        if (report == null) {
            return Result.error("报告不存在");
        }
        
        // 3. 引用检查：差异报告目前没有被其他表引用，直接删除即可
        // 后续如果有关联表，需要在这里检查
        
        // 4. 调用Service层执行删除（包含权限检查、物理删除等）
        try {
            diffCompareService.deleteReport(id);
            log.info("报告删除成功: {}", id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除报告失败: {}", e.getMessage(), e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    /**
     * 批量删除报告
     * 修复：仅超级管理员可操作，增加存在性检查和引用检查
     */
    @ApiOperation("批量删除报告")
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        log.info("批量删除差异报告: {}", ids);
        
        // 1. 参数校验
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的报告");
        }
        
        // 2. 存在性检查：检查所有ID是否都存在
        for (Long id : ids) {
            DiffReport report = diffReportMapper.selectById(id);
            if (report == null) {
                return Result.error("报告不存在: " + id);
            }
        }
        
        // 3. 引用检查：同上，暂无引用
        
        // 4. 执行删除
        try {
            for (Long id : ids) {
                diffCompareService.deleteReport(id);
            }
            log.info("批量删除报告成功，数量: {}", ids.size());
            return Result.success();
        } catch (Exception e) {
            log.error("批量删除报告失败: {}", e.getMessage(), e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 根据导出格式获取Content-Type
     */
    private String getContentType(Integer format) {
        if (format == null) {
            format = 1;
        }
        switch (format) {
            case 1: // Excel
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case 2: // CSV
                return "text/csv;charset=UTF-8";
            case 3: // JSON
                return "application/json;charset=UTF-8";
            default:
                return "application/octet-stream";
        }
    }

    /**
     * 写入错误响应
     */
    private void writeErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        
        Result<Void> result = Result.error(message);
        response.getWriter().write(com.alibaba.fastjson.JSON.toJSONString(result));
        response.getWriter().flush();
    }
}
