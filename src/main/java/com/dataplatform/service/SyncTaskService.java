package com.dataplatform.service;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dataplatform.common.enums.SyncTypeEnum;
import com.dataplatform.common.enums.TaskStatusEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.DataSourceFactory;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.*;
import com.dataplatform.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 同步任务服务
 * 负责数据同步的核心业务逻辑
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class SyncTaskService extends ServiceImpl<SyncTaskMapper, SyncTask> {

    @Autowired
    private SyncTaskMapper syncTaskMapper;
    
    @Autowired
    private DataSourceConfigMapper dataSourceConfigMapper;
    
    @Autowired
    private SyncTaskLogMapper syncTaskLogMapper;
    
    @Autowired
    private CleanRuleMapper cleanRuleMapper;
    
    @Autowired
    private DataSourceFactory dataSourceFactory;
    
    @Autowired
    private DataCleanService dataCleanService;
    
    @Autowired
    private DataDeduplicationService dataDeduplicationService;

    /**
     * 执行同步任务
     * @param taskId 任务ID
     * @param triggerType 触发类型（0-手动，1-定时，2-API）
     * @param executeUserId 执行用户ID
     * @return 执行日志ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long executeTask(Long taskId, Integer triggerType, Long executeUserId) {
        log.info("开始执行同步任务，任务ID: {}, 触发类型: {}", taskId, triggerType);
        
        // 1. 查询任务信息
        SyncTask task = syncTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在: " + taskId);
        }
        if (task.getStatus() != 1) {
            throw new BusinessException("任务已禁用");
        }
        
        // 2. 查询数据源配置
        DataSourceConfig sourceConfig = dataSourceConfigMapper.selectById(task.getSourceDataSourceId());
        DataSourceConfig targetConfig = dataSourceConfigMapper.selectById(task.getTargetDataSourceId());
        
        if (sourceConfig == null) {
            throw new BusinessException("源数据源不存在");
        }
        if (targetConfig == null) {
            throw new BusinessException("目标数据源不存在");
        }
        
        // 3. 创建执行日志
        SyncTaskLog taskLog = createTaskLog(task, triggerType, executeUserId);
        
        try {
            // 4. 更新任务状态为执行中
            task.setTaskStatus(TaskStatusEnum.RUNNING.getCode());
            task.setLastExecuteTime(LocalDateTime.now());
            syncTaskMapper.updateById(task);
            
            // 5. 执行同步
            executeSync(task, sourceConfig, targetConfig, taskLog);
            
            // 6. 同步成功
            taskLog.setExecuteStatus(TaskStatusEnum.SUCCESS.getCode());
            taskLog.setEndTime(LocalDateTime.now());
            taskLog.setDuration(System.currentTimeMillis() - taskLog.getStartTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            
            // 7. 更新任务信息
            task.setTaskStatus(TaskStatusEnum.SUCCESS.getCode());
            task.setLastExecuteResult(1);
            task.setLastExecuteLogId(taskLog.getId());
            task.setTotalExecuteCount(task.getTotalExecuteCount() != null ? task.getTotalExecuteCount() + 1 : 1);
            task.setSuccessCount(task.getSuccessCount() != null ? task.getSuccessCount() + 1 : 1);
            
            // 更新增量同步位置
            if (Objects.equals(task.getSyncType(), SyncTypeEnum.INCREMENTAL_SYNC.getCode()) 
                    && taskLog.getSyncEndPosition() != null) {
                task.setLastSyncPosition(taskLog.getSyncEndPosition());
            }
            
            syncTaskMapper.updateById(task);
            
            log.info("同步任务执行成功，任务ID: {}, 批次号: {}", taskId, taskLog.getBatchNo());
            
        } catch (Exception e) {
            log.error("同步任务执行失败，任务ID: {}", taskId, e);
            
            // 更新日志为失败状态
            taskLog.setExecuteStatus(TaskStatusEnum.FAILED.getCode());
            taskLog.setEndTime(LocalDateTime.now());
            taskLog.setErrorCode("EXEC_FAILED");
            taskLog.setErrorMessage(e.getMessage());
            taskLog.setErrorStack(getStackTrace(e));
            
            // 更新任务状态
            task.setTaskStatus(TaskStatusEnum.FAILED.getCode());
            task.setLastExecuteResult(0);
            task.setTotalExecuteCount(task.getTotalExecuteCount() != null ? task.getTotalExecuteCount() + 1 : 1);
            task.setFailCount(task.getFailCount() != null ? task.getFailCount() + 1 : 1);
            syncTaskMapper.updateById(task);
            
            // 检查是否需要重试
            if (Boolean.TRUE.equals(task.getEnableRetry()) 
                    && task.getMaxRetryCount() != null 
                    && task.getMaxRetryCount() > 0) {
                // 这里由重试服务处理，暂不处理
            }
            
            throw new BusinessException("同步任务执行失败: " + e.getMessage());
        } finally {
            syncTaskLogMapper.updateById(taskLog);
        }
        
        return taskLog.getId();
    }

    /**
     * 执行数据同步
     */
    private void executeSync(SyncTask task, DataSourceConfig sourceConfig, 
                             DataSourceConfig targetConfig, SyncTaskLog taskLog) {
        
        // 1. 获取数据源实现
        IDataSource sourceDataSource = dataSourceFactory.getDataSource(sourceConfig.getSourceType());
        IDataSource targetDataSource = dataSourceFactory.getDataSource(targetConfig.getSourceType());
        
        // 2. 解析字段映射
        List<FieldMapping> fieldMappings = parseFieldMapping(task.getFieldMapping());
        
        // 3. 构建查询条件（增量同步）
        String filterCondition = buildFilterCondition(task, taskLog);
        taskLog.setSyncStartPosition(task.getLastSyncPosition());
        
        // 4. 统计总记录数
        long totalCount = sourceDataSource.getCount(sourceConfig, task.getSourceTableName(), filterCondition);
        taskLog.setTotalReadCount(totalCount);
        syncTaskLogMapper.updateById(taskLog);
        
        log.info("待同步数据总数: {}", totalCount);
        
        if (totalCount == 0) {
            taskLog.setSuccessWriteCount(0L);
            taskLog.setFailCount(0L);
            taskLog.setIgnoreCount(0L);
            return;
        }
        
        // 5. 批量读取和处理
        int batchSize = task.getBatchSize() != null ? task.getBatchSize() : 1000;
        AtomicLong successCount = new AtomicLong(0);
        AtomicLong failCount = new AtomicLong(0);
        AtomicLong ignoreCount = new AtomicLong(0);
        AtomicLong updateCount = new AtomicLong(0);
        AtomicLong insertCount = new AtomicLong(0);
        
        // 这里简化处理：一次性读取所有数据
        // 实际生产环境应该使用分页或游标
        List<Map<String, Object>> sourceData = sourceDataSource.readData(
                sourceConfig, 
                task.getSourceTableName(), 
                null,  // 读取所有字段
                filterCondition
        );
        
        log.info("读取源数据完成，数据量: {}", sourceData.size());
        
        // 6. 数据清洗
        if (Boolean.TRUE.equals(task.getEnableClean()) && task.getCleanRuleIds() != null) {
            List<Long> ruleIds = Arrays.stream(task.getCleanRuleIds().split(","))
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
            List<CleanRule> cleanRules = cleanRuleMapper.selectEnabledByIds(ruleIds);
            
            int beforeClean = sourceData.size();
            sourceData = dataCleanService.cleanData(sourceData, cleanRules);
            ignoreCount.addAndGet(beforeClean - sourceData.size());
            
            log.info("数据清洗完成，清洗后数据量: {}", sourceData.size());
        }
        
        // 7. 数据去重
        if (Boolean.TRUE.equals(task.getEnableDeduplication()) && task.getDeduplicationFields() != null) {
            List<String> dedupFields = Arrays.asList(task.getDeduplicationFields().split(","));
            int beforeDedup = sourceData.size();
            sourceData = dataDeduplicationService.deduplicate(sourceData, dedupFields, task.getDeduplicationStrategy());
            ignoreCount.addAndGet(beforeDedup - sourceData.size());
            
            log.info("数据去重完成，去重后数据量: {}", sourceData.size());
        }
        
        // 8. 字段映射转换
        List<Map<String, Object>> targetData = transformFields(sourceData, fieldMappings, task.getIgnoreUnmappedFields());
        
        // 9. 写入目标数据源
        if (!targetData.isEmpty()) {
            try {
                // 简单实现：全量覆盖写入
                // 实际生产环境可能需要增量更新逻辑
                long written = targetDataSource.writeData(targetConfig, task.getTargetTableName(), targetData);
                successCount.addAndGet(written);
                insertCount.addAndGet(written);
                
                log.info("写入目标数据完成，写入数量: {}", written);
                
            } catch (Exception e) {
                log.error("写入目标数据失败: {}", e.getMessage(), e);
                failCount.addAndGet(targetData.size());
                throw new BusinessException("写入目标数据失败: " + e.getMessage());
            }
        }
        
        // 10. 更新日志统计
        taskLog.setSuccessWriteCount(successCount.get());
        taskLog.setFailCount(failCount.get());
        taskLog.setIgnoreCount(ignoreCount.get());
        taskLog.setUpdateCount(updateCount.get());
        taskLog.setInsertCount(insertCount.get());
        
        // 11. 更新增量同步位置（使用当前时间）
        if (Objects.equals(task.getSyncType(), SyncTypeEnum.INCREMENTAL_SYNC.getCode())) {
            taskLog.setSyncEndPosition(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
    }

    /**
     * 创建任务执行日志
     */
    private SyncTaskLog createTaskLog(SyncTask task, Integer triggerType, Long executeUserId) {
        SyncTaskLog log = new SyncTaskLog();
        log.setTaskId(task.getId());
        log.setTaskName(task.getTaskName());
        log.setBatchNo(generateBatchNo());
        log.setTriggerType(triggerType);
        log.setSyncType(task.getSyncType());
        log.setExecuteStatus(TaskStatusEnum.RUNNING.getCode());
        log.setStartTime(LocalDateTime.now());
        log.setTotalReadCount(0L);
        log.setSuccessWriteCount(0L);
        log.setFailCount(0L);
        log.setIgnoreCount(0L);
        log.setUpdateCount(0L);
        log.setInsertCount(0L);
        log.setDeleteCount(0L);
        log.setIsRetry(false);
        log.setRetryCount(0);
        log.setExecuteUserId(executeUserId);
        
        syncTaskLogMapper.insert(log);
        return log;
    }

    /**
     * 生成批次号
     */
    private String generateBatchNo() {
        return "SYNC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) 
                + String.format("%04d", new Random().nextInt(10000));
    }

    /**
     * 解析字段映射
     */
    private List<FieldMapping> parseFieldMapping(String fieldMappingJson) {
        List<FieldMapping> mappings = new ArrayList<>();
        if (fieldMappingJson == null || fieldMappingJson.isEmpty()) {
            return mappings;
        }
        
        try {
            List<Map> list = JSON.parseArray(fieldMappingJson, Map.class);
            for (Map item : list) {
                FieldMapping mapping = new FieldMapping();
                mapping.setSourceField((String) item.get("sourceField"));
                mapping.setTargetField((String) item.get("targetField"));
                mapping.setTransform((String) item.get("transform"));
                mapping.setRequired(Boolean.TRUE.equals(item.get("required")));
                mappings.add(mapping);
            }
        } catch (Exception e) {
            log.warn("解析字段映射失败: {}", e.getMessage());
        }
        
        return mappings;
    }

    /**
     * 构建查询条件
     */
    private String buildFilterCondition(SyncTask task, SyncTaskLog taskLog) {
        // 全量同步不添加条件
        if (Objects.equals(task.getSyncType(), SyncTypeEnum.FULL_SYNC.getCode())) {
            return null;
        }
        
        // 增量同步
        String incrementalField = task.getIncrementalField();
        String lastPosition = task.getLastSyncPosition();
        
        if (incrementalField == null || lastPosition == null) {
            return null;
        }
        
        // 简单实现：假设增量字段是时间戳类型
        return String.format("%s > '%s'", incrementalField, lastPosition);
    }

    /**
     * 字段映射转换
     */
    private List<Map<String, Object>> transformFields(List<Map<String, Object>> sourceData, 
                                                       List<FieldMapping> fieldMappings,
                                                       Boolean ignoreUnmapped) {
        List<Map<String, Object>> targetData = new ArrayList<>();
        
        if (fieldMappings.isEmpty()) {
            // 没有字段映射，直接返回原数据
            return sourceData;
        }
        
        for (Map<String, Object> row : sourceData) {
            Map<String, Object> targetRow = new LinkedHashMap<>();
            boolean valid = true;
            
            for (FieldMapping mapping : fieldMappings) {
                Object value = row.get(mapping.getSourceField());
                
                // 必填字段检查
                if (mapping.isRequired() && value == null) {
                    valid = false;
                    break;
                }
                
                // 转换处理（简化）
                Object transformedValue = transformValue(value, mapping.getTransform());
                
                targetRow.put(mapping.getTargetField(), transformedValue);
            }
            
            // 不忽略未映射字段时，添加其他字段
            if (!Boolean.TRUE.equals(ignoreUnmapped)) {
                for (Map.Entry<String, Object> entry : row.entrySet()) {
                    boolean isMapped = fieldMappings.stream()
                            .anyMatch(m -> m.getSourceField().equals(entry.getKey()));
                    if (!isMapped) {
                        targetRow.put(entry.getKey(), entry.getValue());
                    }
                }
            }
            
            if (valid) {
                targetData.add(targetRow);
            }
        }
        
        return targetData;
    }

    /**
     * 值转换
     */
    private Object transformValue(Object value, String transform) {
        if (value == null || transform == null || transform.isEmpty()) {
            return value;
        }
        
        // 简单实现：支持 trim 和 toUpperCase、toLowerCase
        switch (transform.toLowerCase()) {
            case "trim":
                return value.toString().trim();
            case "touppercase":
                return value.toString().toUpperCase();
            case "tolowercase":
                return value.toString().toLowerCase();
            default:
                return value;
        }
    }

    /**
     * 获取异常堆栈
     */
    private String getStackTrace(Exception e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append(element.toString()).append("\n");
        }
        return sb.length() > 4000 ? sb.substring(0, 4000) : sb.toString();
    }

    /**
     * 字段映射内部类
     */
    @lombok.Data
    public static class FieldMapping {
        private String sourceField;
        private String targetField;
        private String transform;
        private boolean required;
    }
}
