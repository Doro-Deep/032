package com.dataplatform.scheduler;

import com.dataplatform.service.SyncTaskService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 同步任务Job
 * 由Quartz调度执行同步任务
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class SyncJob implements Job {

    @Autowired
    private SyncTaskService syncTaskService;

    /**
     * 执行任务
     */
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        // 从JobDataMap中获取任务ID
        Long taskId = context.getJobDetail().getJobDataMap().getLong("taskId");
        String taskName = context.getJobDetail().getJobDataMap().getString("taskName");
        
        log.info("定时任务触发，任务ID: {}, 任务名称: {}", taskId, taskName);
        
        try {
            // 执行同步任务
            Long logId = syncTaskService.executeTask(taskId, 1, null);
            log.info("定时任务执行完成，任务ID: {}, 日志ID: {}", taskId, logId);
            
        } catch (Exception e) {
            log.error("定时任务执行失败，任务ID: {}", taskId, e);
            throw new JobExecutionException(e);
        }
    }
}
