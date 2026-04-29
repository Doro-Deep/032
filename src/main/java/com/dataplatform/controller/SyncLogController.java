package com.dataplatform.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dataplatform.common.Result;
import com.dataplatform.entity.SyncTaskLog;
import com.dataplatform.mapper.SyncTaskLogMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

/**
 * 同步日志控制器
 * 提供同步任务执行日志的查询接口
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
@Api(tags = "同步日志管理")
@RestController
@RequestMapping("/log")
public class SyncLogController {

    @Autowired
    private SyncTaskLogMapper syncTaskLogMapper;

    /**
     * 分页查询日志列表
     */
    @ApiOperation("分页查询日志列表")
    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Page<SyncTaskLog>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("任务ID") @RequestParam(required = false) Long taskId,
            @ApiParam("执行状态") @RequestParam(required = false) Integer executeStatus,
            @ApiParam("触发类型") @RequestParam(required = false) Integer triggerType) {
        
        Page<SyncTaskLog> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<SyncTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Objects.nonNull(taskId), SyncTaskLog::getTaskId, taskId);
        wrapper.eq(Objects.nonNull(executeStatus), SyncTaskLog::getExecuteStatus, executeStatus);
        wrapper.eq(Objects.nonNull(triggerType), SyncTaskLog::getTriggerType, triggerType);
        wrapper.orderByDesc(SyncTaskLog::getCreateTime);
        
        Page<SyncTaskLog> result = syncTaskLogMapper.selectPage(page, wrapper);
        
        return Result.success(result);
    }

    /**
     * 根据ID查询日志详情
     */
    @ApiOperation("查询日志详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<SyncTaskLog> getById(@PathVariable Long id) {
        SyncTaskLog log = syncTaskLogMapper.selectById(id);
        if (log == null) {
            return Result.error("日志不存在");
        }
        return Result.success(log);
    }

    /**
     * 查询任务的最近日志
     */
    @ApiOperation("查询任务的最近日志")
    @GetMapping("/task/{taskId}/recent")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<SyncTaskLog>> getRecentLogs(
            @PathVariable Long taskId,
            @ApiParam("查询数量") @RequestParam(defaultValue = "10") Integer limit) {
        
        if (limit > 100) {
            limit = 100;
        }
        
        List<SyncTaskLog> logs = syncTaskLogMapper.selectRecentLogs(taskId, limit);
        
        return Result.success(logs);
    }

    /**
     * 查询执行中的任务日志
     */
    @ApiOperation("查询执行中的任务日志")
    @GetMapping("/running")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<SyncTaskLog>> getRunningLogs() {
        List<SyncTaskLog> logs = syncTaskLogMapper.selectRunningLogs();
        return Result.success(logs);
    }

    /**
     * 根据批次号查询日志
     */
    @ApiOperation("根据批次号查询日志")
    @GetMapping("/batch/{batchNo}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<SyncTaskLog> getByBatchNo(@PathVariable String batchNo) {
        SyncTaskLog log = syncTaskLogMapper.selectByBatchNo(batchNo);
        if (log == null) {
            return Result.error("日志不存在");
        }
        return Result.success(log);
    }

    /**
     * 删除日志
     */
    @ApiOperation("删除日志")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除日志: {}", id);
        
        SyncTaskLog log = syncTaskLogMapper.selectById(id);
        if (log == null) {
            return Result.error("日志不存在");
        }
        
        syncTaskLogMapper.deleteById(id);
        
        return Result.success();
    }

    /**
     * 批量删除日志
     */
    @ApiOperation("批量删除日志")
    @DeleteMapping("/batch")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        log.info("批量删除日志: {}", ids);
        
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的日志");
        }
        
        syncTaskLogMapper.deleteBatchIds(ids);
        
        return Result.success();
    }
}
