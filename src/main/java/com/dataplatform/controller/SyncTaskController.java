package com.dataplatform.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dataplatform.common.Result;
import com.dataplatform.common.enums.TaskStatusEnum;
import com.dataplatform.entity.SyncTask;
import com.dataplatform.mapper.SyncTaskMapper;
import com.dataplatform.service.SyncTaskService;
import com.dataplatform.service.TaskSchedulerService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 同步任务管理控制器
 * 提供同步任务的增删改查、执行、调度等接口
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
@Api(tags = "同步任务管理")
@RestController
@RequestMapping("/task")
public class SyncTaskController {

    @Autowired
    private SyncTaskMapper syncTaskMapper;

    @Autowired
    private SyncTaskService syncTaskService;

    @Autowired
    private TaskSchedulerService taskSchedulerService;

    /**
     * 分页查询任务列表
     */
    @ApiOperation("分页查询任务列表")
    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Page<SyncTask>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("任务名称") @RequestParam(required = false) String taskName,
            @ApiParam("任务状态") @RequestParam(required = false) Integer taskStatus,
            @ApiParam("同步类型") @RequestParam(required = false) Integer syncType) {
        
        Page<SyncTask> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<SyncTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(taskName), SyncTask::getTaskName, taskName);
        wrapper.eq(Objects.nonNull(taskStatus), SyncTask::getTaskStatus, taskStatus);
        wrapper.eq(Objects.nonNull(syncType), SyncTask::getSyncType, syncType);
        wrapper.orderByDesc(SyncTask::getCreateTime);
        
        Page<SyncTask> result = syncTaskMapper.selectPage(page, wrapper);
        
        return Result.success(result);
    }

    /**
     * 查询所有任务
     */
    @ApiOperation("查询所有任务")
    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<List<SyncTask>> listAll() {
        List<SyncTask> list = syncTaskMapper.selectList(
                new LambdaQueryWrapper<SyncTask>()
                        .orderByDesc(SyncTask::getCreateTime)
        );
        return Result.success(list);
    }

    /**
     * 根据ID查询任务详情
     */
    @ApiOperation("查询任务详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<SyncTask> getById(@PathVariable Long id) {
        SyncTask task = syncTaskMapper.selectById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        return Result.success(task);
    }

    /**
     * 创建任务
     */
    @ApiOperation("创建任务")
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<SyncTask> create(@RequestBody SyncTask task) {
        log.info("创建同步任务: {}", task.getTaskName());
        
        // 验证必填项
        if (StrUtil.isBlank(task.getTaskName())) {
            return Result.error("任务名称不能为空");
        }
        if (StrUtil.isBlank(task.getTaskCode())) {
            return Result.error("任务编码不能为空");
        }
        if (task.getSourceDataSourceId() == null) {
            return Result.error("源数据源不能为空");
        }
        if (task.getTargetDataSourceId() == null) {
            return Result.error("目标数据源不能为空");
        }
        
        // 检查任务编码是否重复
        SyncTask existing = syncTaskMapper.selectByTaskCode(task.getTaskCode());
        if (existing != null) {
            return Result.error("任务编码已存在");
        }
        
        // 设置默认值
        task.setTaskStatus(TaskStatusEnum.PENDING.getCode());
        task.setStatus(1);
        task.setDeleted(0);
        task.setTotalExecuteCount(0);
        task.setSuccessCount(0);
        task.setFailCount(0);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        
        // 设置默认配置
        if (task.getSyncType() == null) {
            task.setSyncType(1); // 默认全量同步
        }
        if (task.getBatchSize() == null) {
            task.setBatchSize(1000);
        }
        if (task.getEnableClean() == null) {
            task.setEnableClean(false);
        }
        if (task.getEnableDeduplication() == null) {
            task.setEnableDeduplication(false);
        }
        if (task.getEnableRetry() == null) {
            task.setEnableRetry(true);
        }
        if (task.getMaxRetryCount() == null) {
            task.setMaxRetryCount(3);
        }
        if (task.getRetryInterval() == null) {
            task.setRetryInterval(5);
        }
        
        syncTaskMapper.insert(task);
        
        log.info("同步任务创建成功: {}", task.getId());
        
        return Result.success("创建成功", task);
    }

    /**
     * 更新任务
     */
    @ApiOperation("更新任务")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<SyncTask> update(@PathVariable Long id, @RequestBody SyncTask task) {
        log.info("更新同步任务: {}", id);
        
        SyncTask existing = syncTaskMapper.selectById(id);
        if (existing == null) {
            return Result.error("任务不存在");
        }
        
        task.setId(id);
        task.setUpdateTime(LocalDateTime.now());
        
        syncTaskMapper.updateById(task);
        
        // 如果是定时任务，需要重新调度
        try {
            if (task.getStatus() != null && task.getStatus() == 1) {
                taskSchedulerService.scheduleTask(task);
            } else {
                taskSchedulerService.unscheduleTask(id);
            }
        } catch (SchedulerException e) {
            log.error("重新调度任务失败: {}", e.getMessage());
        }
        
        log.info("同步任务更新成功: {}", id);
        
        return Result.success("更新成功", task);
    }

    /**
     * 删除任务
     */
    @ApiOperation("删除任务")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除同步任务: {}", id);
        
        SyncTask task = syncTaskMapper.selectById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        // 取消调度
        try {
            taskSchedulerService.unscheduleTask(id);
        } catch (SchedulerException e) {
            log.error("取消任务调度失败: {}", e.getMessage());
        }
        
        syncTaskMapper.deleteById(id);
        
        log.info("同步任务删除成功: {}", id);
        
        return Result.success();
    }

    /**
     * 启用/禁用任务
     */
    @ApiOperation("启用/禁用任务")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        log.info("更新任务状态: {}, 状态: {}", id, status);
        
        SyncTask task = syncTaskMapper.selectById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        task.setStatus(status);
        task.setUpdateTime(LocalDateTime.now());
        syncTaskMapper.updateById(task);
        
        // 调度/取消调度
        try {
            if (status == 1) {
                taskSchedulerService.scheduleTask(task);
            } else {
                taskSchedulerService.unscheduleTask(id);
            }
        } catch (SchedulerException e) {
            log.error("调度任务失败: {}", e.getMessage());
            return Result.error("调度任务失败: " + e.getMessage());
        }
        
        return Result.success();
    }

    /**
     * 立即执行任务
     */
    @ApiOperation("立即执行任务")
    @PostMapping("/{id}/execute")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Long> execute(@PathVariable Long id) {
        log.info("立即执行任务: {}", id);
        
        SyncTask task = syncTaskMapper.selectById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        if (task.getStatus() != 1) {
            return Result.error("任务已禁用");
        }
        
        try {
            // 获取当前登录用户ID
            Long executeUserId = getCurrentUserId();
            
            // 执行任务
            Long logId = syncTaskService.executeTask(id, 0, executeUserId);
            
            log.info("任务执行成功: {}, 日志ID: {}", id, logId);
            
            return Result.success("执行成功", logId);
            
        } catch (Exception e) {
            log.error("任务执行失败: {}", id, e);
            return Result.error("执行失败: " + e.getMessage());
        }
    }

    /**
     * 暂停任务调度
     */
    @ApiOperation("暂停任务调度")
    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> pause(@PathVariable Long id) {
        log.info("暂停任务: {}", id);
        
        try {
            taskSchedulerService.pauseTask(id);
            
            // 更新任务状态
            SyncTask task = syncTaskMapper.selectById(id);
            if (task != null) {
                task.setTaskStatus(TaskStatusEnum.PAUSED.getCode());
                syncTaskMapper.updateById(task);
            }
            
            return Result.success();
            
        } catch (SchedulerException e) {
            log.error("暂停任务失败: {}", e.getMessage());
            return Result.error("暂停任务失败: " + e.getMessage());
        }
    }

    /**
     * 恢复任务调度
     */
    @ApiOperation("恢复任务调度")
    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')")
    public Result<Void> resume(@PathVariable Long id) {
        log.info("恢复任务: {}", id);
        
        try {
            taskSchedulerService.resumeTask(id);
            
            // 更新任务状态
            SyncTask task = syncTaskMapper.selectById(id);
            if (task != null) {
                task.setTaskStatus(TaskStatusEnum.PENDING.getCode());
                syncTaskMapper.updateById(task);
            }
            
            return Result.success();
            
        } catch (SchedulerException e) {
            log.error("恢复任务失败: {}", e.getMessage());
            return Result.error("恢复任务失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        // 这里简化处理，实际应该从Token或Principal中获取
        return null;
    }
}
