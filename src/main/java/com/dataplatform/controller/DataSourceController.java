package com.dataplatform.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dataplatform.common.Result;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.DataSourceFactory;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import com.dataplatform.mapper.DataSourceConfigMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 数据源管理控制器
 * 提供数据源的增删改查、连接测试等接口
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
@Api(tags = "数据源管理")
@RestController
@RequestMapping("/datasource")
public class DataSourceController {

    @Autowired
    private DataSourceConfigMapper dataSourceConfigMapper;

    @Autowired
    private DataSourceFactory dataSourceFactory;

    /**
     * 分页查询数据源列表
     * 修复：使用 Objects.nonNull(status) 明确检查非空
     */
    @ApiOperation("分页查询数据源列表")
    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Page<DataSourceConfig>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("数据源名称") @RequestParam(required = false) String sourceName,
            @ApiParam("数据源类型") @RequestParam(required = false) Integer sourceType,
            @ApiParam("状态") @RequestParam(required = false) Integer status) {
        
        Page<DataSourceConfig> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<DataSourceConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(sourceName), DataSourceConfig::getSourceName, sourceName);
        wrapper.eq(Objects.nonNull(sourceType), DataSourceConfig::getSourceType, sourceType);
        wrapper.eq(Objects.nonNull(status), DataSourceConfig::getStatus, status);
        wrapper.orderByDesc(DataSourceConfig::getCreateTime);
        
        Page<DataSourceConfig> result = dataSourceConfigMapper.selectPage(page, wrapper);
        
        return Result.success(result);
    }

    /**
     * 查询所有启用的数据源
     */
    @ApiOperation("查询所有启用的数据源")
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<DataSourceConfig>> listAll() {
        List<DataSourceConfig> list = dataSourceConfigMapper.selectList(
                new LambdaQueryWrapper<DataSourceConfig>()
                        .eq(DataSourceConfig::getStatus, 1)
                        .orderByDesc(DataSourceConfig::getCreateTime)
        );
        
        // 隐藏敏感信息
        for (DataSourceConfig config : list) {
            config.setPassword(null);
        }
        
        return Result.success(list);
    }

    /**
     * 根据ID查询数据源详情
     */
    @ApiOperation("查询数据源详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DataSourceConfig> getById(@PathVariable Long id) {
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        // 隐藏敏感信息
        config.setPassword(null);
        
        return Result.success(config);
    }

    /**
     * 创建数据源
     */
    @ApiOperation("创建数据源")
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DataSourceConfig> create(@RequestBody DataSourceConfig config) {
        log.info("创建数据源: {}", config.getSourceName());
        
        // 验证必填项
        if (StrUtil.isBlank(config.getSourceName())) {
            return Result.error("数据源名称不能为空");
        }
        if (config.getSourceType() == null) {
            return Result.error("数据源类型不能为空");
        }
        
        // 设置默认值
        config.setStatus(1);
        config.setDeleted(0);
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());
        
        // 密码加密（简单处理，实际应该使用加密器）
        if (StrUtil.isNotBlank(config.getPassword())) {
            // 这里可以添加密码加密逻辑
        }
        
        dataSourceConfigMapper.insert(config);
        
        log.info("数据源创建成功: {}", config.getId());
        
        return Result.success("创建成功", config);
    }

    /**
     * 更新数据源
     */
    @ApiOperation("更新数据源")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<DataSourceConfig> update(@PathVariable Long id, @RequestBody DataSourceConfig config) {
        log.info("更新数据源: {}", id);
        
        DataSourceConfig existing = dataSourceConfigMapper.selectById(id);
        if (existing == null) {
            return Result.error("数据源不存在");
        }
        
        config.setId(id);
        config.setUpdateTime(LocalDateTime.now());
        
        // 如果密码为空，不更新密码
        if (StrUtil.isBlank(config.getPassword())) {
            config.setPassword(existing.getPassword());
        }
        
        dataSourceConfigMapper.updateById(config);
        
        log.info("数据源更新成功: {}", id);
        
        return Result.success("更新成功", config);
    }

    /**
     * 删除数据源
     */
    @ApiOperation("删除数据源")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除数据源: {}", id);
        
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        dataSourceConfigMapper.deleteById(id);
        
        log.info("数据源删除成功: {}", id);
        
        return Result.success();
    }

    /**
     * 测试数据源连接
     */
    @ApiOperation("测试数据源连接")
    @PostMapping("/test/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Boolean> testConnection(@PathVariable Long id) {
        log.info("测试数据源连接: {}", id);
        
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        try {
            IDataSource dataSource = dataSourceFactory.getDataSource(config.getSourceType());
            boolean success = dataSource.testConnection(config);
            
            // 更新测试结果
            config.setLastTestTime(LocalDateTime.now());
            config.setLastTestResult(success ? 1 : 0);
            dataSourceConfigMapper.updateById(config);
            
            if (success) {
                log.info("数据源连接测试成功: {}", id);
                return Result.success("连接成功", true);
            } else {
                log.warn("数据源连接测试失败: {}", id);
                return Result.error("连接失败");
            }
            
        } catch (Exception e) {
            log.error("测试数据源连接失败: {}", e.getMessage(), e);
            
            // 更新测试结果
            config.setLastTestTime(LocalDateTime.now());
            config.setLastTestResult(0);
            dataSourceConfigMapper.updateById(config);
            
            return Result.error("连接失败: " + e.getMessage());
        }
    }

    /**
     * 获取数据源的表名列表
     */
    @ApiOperation("获取数据源表名列表")
    @GetMapping("/{id}/tables")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<String>> getTables(@PathVariable Long id) {
        log.info("获取数据源表名列表: {}", id);
        
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        try {
            IDataSource dataSource = dataSourceFactory.getDataSource(config.getSourceType());
            List<String> tables = dataSource.getTableNames(config);
            
            return Result.success(tables);
            
        } catch (Exception e) {
            log.error("获取表名列表失败: {}", e.getMessage(), e);
            throw new BusinessException("获取表名列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取表的字段信息
     */
    @ApiOperation("获取表字段信息")
    @GetMapping("/{id}/tables/{tableName}/fields")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Map<String, String>> getTableFields(
            @PathVariable Long id,
            @PathVariable String tableName) {
        log.info("获取表字段信息: {} - {}", id, tableName);
        
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        try {
            IDataSource dataSource = dataSourceFactory.getDataSource(config.getSourceType());
            Map<String, String> fields = dataSource.getTableFields(config, tableName);
            
            return Result.success(fields);
            
        } catch (Exception e) {
            log.error("获取表字段信息失败: {}", e.getMessage(), e);
            throw new BusinessException("获取表字段信息失败: " + e.getMessage());
        }
    }

    /**
     * 预览表数据
     */
    @ApiOperation("预览表数据")
    @PostMapping("/{id}/preview")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<Map<String, Object>>> previewData(
            @PathVariable Long id,
            @RequestBody PreviewRequest request) {
        log.info("预览表数据: {} - {}", id, request.getTableName());
        
        DataSourceConfig config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("数据源不存在");
        }
        
        try {
            IDataSource dataSource = dataSourceFactory.getDataSource(config.getSourceType());
            
            // 限制预览数量
            int limit = request.getLimit() != null && request.getLimit() > 0 ? request.getLimit() : 100;
            if (limit > 1000) {
                limit = 1000;
            }
            
            List<Map<String, Object>> data = dataSource.readData(
                    config, 
                    request.getTableName(), 
                    request.getFields()
            );
            
            if (data.size() > limit) {
                data = data.subList(0, limit);
            }
            
            return Result.success(data);
            
        } catch (Exception e) {
            log.error("预览数据失败: {}", e.getMessage(), e);
            throw new BusinessException("预览数据失败: " + e.getMessage());
        }
    }

    /**
     * 预览请求DTO
     */
    @lombok.Data
    public static class PreviewRequest {
        private String tableName;
        private List<String> fields;
        private Integer limit;
    }
}
