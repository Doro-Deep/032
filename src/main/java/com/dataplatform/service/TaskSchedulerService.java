package com.dataplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataplatform.common.enums.ScheduleTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.entity.SyncTask;
import com.dataplatform.mapper.SyncTaskMapper;
import com.dataplatform.scheduler.SyncJob;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * 任务调度服务
 * 管理Quartz定时任务的创建、启动、暂停、删除等操作
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class TaskSchedulerService {

    @Autowired
    private Scheduler scheduler;

    @Autowired
    private SyncTaskMapper syncTaskMapper;

    /**
     * 任务组名称
     */
    private static final String JOB_GROUP = "SYNC_TASK_GROUP";
    private static final String TRIGGER_GROUP = "SYNC_TRIGGER_GROUP";

    /**
     * 应用启动时初始化定时任务
     */
    @PostConstruct
    public void init() {
        log.info("初始化定时任务...");
        
        try {
            // 查询所有启用的定时任务
            List<SyncTask> tasks = syncTaskMapper.selectList(
                    new LambdaQueryWrapper<SyncTask>()
                            .eq(SyncTask::getStatus, 1)
                            .ne(SyncTask::getScheduleType, ScheduleTypeEnum.MANUAL.getCode())
            );
            
            for (SyncTask task : tasks) {
                try {
                    scheduleTask(task);
                    log.info("初始化定时任务: {} ({})", task.getTaskName(), task.getTaskCode());
                } catch (Exception e) {
                    log.error("初始化定时任务失败: {}", task.getTaskName(), e);
                }
            }
            
            log.info("定时任务初始化完成，共{}个任务", tasks.size());
            
        } catch (Exception e) {
            log.error("初始化定时任务失败", e);
        }
    }

    /**
     * 创建并调度任务
     * @param task 同步任务
     */
    public void scheduleTask(SyncTask task) throws SchedulerException {
        if (task == null || task.getId() == null) {
            throw new BusinessException("任务信息不能为空");
        }
        
        // 检查调度类型
        Integer scheduleType = task.getScheduleType();
        if (scheduleType == null || scheduleType == ScheduleTypeEnum.MANUAL.getCode()) {
            log.info("任务{}为手动触发，不创建定时任务", task.getTaskName());
            return;
        }
        
        // 先删除已存在的任务
        unscheduleTask(task.getId());
        
        // 创建JobDetail
        JobDetail jobDetail = JobBuilder.newJob(SyncJob.class)
                .withIdentity(getJobKey(task.getId()), JOB_GROUP)
                .withDescription(task.getTaskName())
                .usingJobData("taskId", task.getId())
                .usingJobData("taskName", task.getTaskName())
                .storeDurably()
                .build();
        
        // 创建Trigger
        Trigger trigger = buildTrigger(task);
        
        // 调度任务
        scheduler.scheduleJob(jobDetail, trigger);
        
        log.info("任务调度成功: {} (ID: {})", task.getTaskName(), task.getId());
    }

    /**
     * 暂停任务
     * @param taskId 任务ID
     */
    public void pauseTask(Long taskId) throws SchedulerException {
        JobKey jobKey = getJobKey(taskId);
        if (scheduler.checkExists(jobKey)) {
            scheduler.pauseJob(jobKey);
            log.info("任务已暂停: {}", taskId);
        }
    }

    /**
     * 恢复任务
     * @param taskId 任务ID
     */
    public void resumeTask(Long taskId) throws SchedulerException {
        JobKey jobKey = getJobKey(taskId);
        if (scheduler.checkExists(jobKey)) {
            scheduler.resumeJob(jobKey);
            log.info("任务已恢复: {}", taskId);
        }
    }

    /**
     * 取消任务调度
     * @param taskId 任务ID
     */
    public void unscheduleTask(Long taskId) throws SchedulerException {
        JobKey jobKey = getJobKey(taskId);
        TriggerKey triggerKey = getTriggerKey(taskId);
        
        if (scheduler.checkExists(triggerKey)) {
            scheduler.unscheduleJob(triggerKey);
        }
        if (scheduler.checkExists(jobKey)) {
            scheduler.deleteJob(jobKey);
        }
        
        log.info("任务已取消调度: {}", taskId);
    }

    /**
     * 立即执行一次任务
     * @param taskId 任务ID
     */
    public void triggerTask(Long taskId) throws SchedulerException {
        JobKey jobKey = getJobKey(taskId);
        if (scheduler.checkExists(jobKey)) {
            scheduler.triggerJob(jobKey);
            log.info("立即触发任务: {}", taskId);
        }
    }

    /**
     * 获取任务下次执行时间
     * @param taskId 任务ID
     * @return 下次执行时间
     */
    public LocalDateTime getNextFireTime(Long taskId) {
        try {
            TriggerKey triggerKey = getTriggerKey(taskId);
            Trigger trigger = scheduler.getTrigger(triggerKey);
            if (trigger != null) {
                Date nextFireTime = trigger.getNextFireTime();
                if (nextFireTime != null) {
                    return nextFireTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
                }
            }
        } catch (SchedulerException e) {
            log.error("获取任务下次执行时间失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 检查任务是否正在运行
     * @param taskId 任务ID
     * @return 是否运行中
     */
    public boolean isRunning(Long taskId) {
        try {
            List<JobExecutionContext> executingJobs = scheduler.getCurrentlyExecutingJobs();
            for (JobExecutionContext context : executingJobs) {
                if (getJobKey(taskId).equals(context.getJobDetail().getKey())) {
                    return true;
                }
            }
        } catch (SchedulerException e) {
            log.error("检查任务运行状态失败: {}", e.getMessage());
        }
        return false;
    }

    /**
     * 构建Trigger
     */
    private Trigger buildTrigger(SyncTask task) {
        TriggerBuilder<Trigger> triggerBuilder = TriggerBuilder.newTrigger()
                .withIdentity(getTriggerKey(task.getId()), TRIGGER_GROUP)
                .withDescription(task.getTaskName());
        
        Integer scheduleType = task.getScheduleType();
        
        if (scheduleType == null) {
            scheduleType = ScheduleTypeEnum.MANUAL.getCode();
        }
        
        switch (ScheduleTypeEnum.getByCode(scheduleType)) {
            case CRON:
                // CRON表达式
                String cronExpression = task.getCronExpression();
                if (cronExpression == null || cronExpression.isEmpty()) {
                    throw new BusinessException("CRON表达式不能为空");
                }
                try {
                    CronScheduleBuilder cronSchedule = CronScheduleBuilder.cronSchedule(cronExpression);
                    triggerBuilder.withSchedule(cronSchedule);
                } catch (Exception e) {
                    throw new BusinessException("无效的CRON表达式: " + cronExpression);
                }
                break;
                
            case FIXED_RATE:
                // 固定频率
                Integer fixedRate = task.getFixedRate();
                if (fixedRate == null || fixedRate <= 0) {
                    throw new BusinessException("固定频率必须大于0");
                }
                triggerBuilder.withSchedule(
                        SimpleScheduleBuilder.simpleSchedule()
                                .withIntervalInSeconds(fixedRate)
                                .repeatForever()
                );
                break;
                
            case FIXED_DELAY:
                // 固定延迟
                Integer fixedDelay = task.getFixedDelay();
                if (fixedDelay == null || fixedDelay <= 0) {
                    throw new BusinessException("固定延迟必须大于0");
                }
                triggerBuilder.withSchedule(
                        SimpleScheduleBuilder.simpleSchedule()
                                .withIntervalInSeconds(fixedDelay)
                                .repeatForever()
                );
                break;
                
            case MANUAL:
            default:
                // 手动触发，不创建trigger
                throw new BusinessException("手动触发的任务不需要调度");
        }
        
        return triggerBuilder.build();
    }

    /**
     * 生成JobKey
     */
    private JobKey getJobKey(Long taskId) {
        return new JobKey("JOB_" + taskId, JOB_GROUP);
    }

    /**
     * 生成TriggerKey
     */
    private TriggerKey getTriggerKey(Long taskId) {
        return new TriggerKey("TRIGGER_" + taskId, TRIGGER_GROUP);
    }
}
