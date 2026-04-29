package com.dataplatform.controller;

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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据差异对比控制器
 * 提供数据差异对比、报告查询、导出等接口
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
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<DiffReport> compare(@RequestBody DiffCompareService.DiffCompareRequest request) {
        log.info("执行数据差异对比");
        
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
     */
    @ApiOperation("分页查询对比报告列表")
    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Page<DiffReport>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("任务名称") @RequestParam(required = false) String taskName,
            @ApiParam("状态") @RequestParam(required = false) Integer status) {
        
        Page<DiffReport> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<DiffReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(taskName != null && !taskName.isEmpty(), DiffReport::getTaskName, taskName);
        wrapper.eq(status != null, DiffReport::getStatus, status);
        wrapper.orderByDesc(DiffReport::getCreateTime);
        
        Page<DiffReport> result = diffReportMapper.selectPage(page, wrapper);
        
        return Result.success(result);
    }

    /**
     * 根据ID查询报告详情
     */
    @ApiOperation("查询报告详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<DiffReport> getById(@PathVariable Long id) {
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
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<DiffReport> getByReportNo(@PathVariable String reportNo) {
        DiffReport report = diffReportMapper.selectByReportNo(reportNo);
        if (report == null) {
            return Result.error("报告不存在");
        }
        return Result.success(report);
    }

    /**
     * 导出差异报告
     */
    @ApiOperation("导出差异报告")
    @PostMapping("/{id}/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<String> export(
            @PathVariable Long id,
            @ApiParam("导出格式：1-Excel，2-CSV，3-JSON") @RequestParam(defaultValue = "1") Integer format) {
        
        log.info("导出差异报告: {}, 格式: {}", id, format);
        
        try {
            String filePath = diffCompareService.exportReport(id, format);
            return Result.success("导出成功", filePath);
        } catch (Exception e) {
            log.error("导出报告失败: {}", e.getMessage(), e);
            return Result.error("导出失败: " + e.getMessage());
        }
    }

    /**
     * 删除报告
     */
    @ApiOperation("删除报告")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除差异报告: {}", id);
        
        DiffReport report = diffReportMapper.selectById(id);
        if (report == null) {
            return Result.error("报告不存在");
        }
        
        diffReportMapper.deleteById(id);
        
        return Result.success();
    }

    /**
     * 批量删除报告
     */
    @ApiOperation("批量删除报告")
    @DeleteMapping("/batch")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        log.info("批量删除差异报告: {}", ids);
        
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的报告");
        }
        
        diffReportMapper.deleteBatchIds(ids);
        
        return Result.success();
    }
}
