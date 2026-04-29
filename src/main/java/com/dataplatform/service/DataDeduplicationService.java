package com.dataplatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据去重服务
 * 提供数据去重功能，支持多种去重策略
 * 
 * 去重策略说明：
 * 1. 保留第一条：当遇到重复数据时，保留第一次出现的记录
 * 2. 保留最后一条：当遇到重复数据时，保留最后一次出现的记录
 * 3. 自定义：根据指定字段的值决定保留哪条（如最大值、最新时间等）
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class DataDeduplicationService {

    /**
     * 数据去重
     * @param dataList 原始数据列表
     * @param keyFields 去重关键字段（多个字段组合作为去重依据）
     * @param strategy 去重策略：1-保留第一条，2-保留最后一条，3-自定义
     * @return 去重后的数据列表
     */
    public List<Map<String, Object>> deduplicate(List<Map<String, Object>> dataList, 
                                                   List<String> keyFields,
                                                   Integer strategy) {
        if (dataList == null || dataList.isEmpty()) {
            return new ArrayList<>();
        }
        
        if (keyFields == null || keyFields.isEmpty()) {
            log.warn("去重关键字段为空，跳过去重");
            return dataList;
        }
        
        // 默认策略：保留第一条
        if (strategy == null) {
            strategy = 1;
        }
        
        log.info("开始数据去重，原始数据量: {}, 去重字段: {}, 策略: {}", 
                dataList.size(), keyFields, strategy);
        
        Map<String, Map<String, Object>> dedupMap = new LinkedHashMap<>();
        int duplicateCount = 0;
        
        for (Map<String, Object> row : dataList) {
            // 生成去重键
            String dedupKey = generateDedupKey(row, keyFields);
            
            if (dedupKey == null || dedupKey.isEmpty()) {
                // 关键字段为空，保留原数据
                continue;
            }
            
            if (!dedupMap.containsKey(dedupKey)) {
                // 新数据，添加到Map
                dedupMap.put(dedupKey, row);
            } else {
                // 重复数据，根据策略处理
                duplicateCount++;
                
                switch (strategy) {
                    case 1: // 保留第一条，不做处理
                        break;
                    case 2: // 保留最后一条，覆盖
                        dedupMap.put(dedupKey, row);
                        break;
                    case 3: // 自定义策略，需要更多配置
                        // 这里简化处理：保留非空字段较多的记录
                        Map<String, Object> existing = dedupMap.get(dedupKey);
                        int existingNonNull = countNonNull(existing);
                        int currentNonNull = countNonNull(row);
                        if (currentNonNull > existingNonNull) {
                            dedupMap.put(dedupKey, row);
                        }
                        break;
                    default:
                        break;
                }
            }
        }
        
        List<Map<String, Object>> result = new ArrayList<>(dedupMap.values());
        
        log.info("数据去重完成，去重后数据量: {}, 去除重复数: {}", result.size(), duplicateCount);
        
        return result;
    }

    /**
     * 根据指定字段生成去重键
     * @param row 数据行
     * @param keyFields 关键字段列表
     * @return 去重键字符串
     */
    private String generateDedupKey(Map<String, Object> row, List<String> keyFields) {
        if (row == null || keyFields == null || keyFields.isEmpty()) {
            return null;
        }
        
        StringBuilder keyBuilder = new StringBuilder();
        boolean hasValue = false;
        
        for (int i = 0; i < keyFields.size(); i++) {
            String field = keyFields.get(i);
            Object value = row.get(field);
            
            if (i > 0) {
                keyBuilder.append("|");
            }
            
            if (value != null) {
                keyBuilder.append(value.toString());
                hasValue = true;
            } else {
                keyBuilder.append("NULL");
            }
        }
        
        return hasValue ? keyBuilder.toString() : null;
    }

    /**
     * 统计非空字段数量
     */
    private int countNonNull(Map<String, Object> row) {
        if (row == null) {
            return 0;
        }
        return (int) row.values().stream()
                .filter(v -> v != null && !v.toString().isEmpty())
                .count();
    }

    /**
     * 根据主键字段合并两条记录
     * 优先保留非空值
     */
    private Map<String, Object> mergeRecords(Map<String, Object> record1, Map<String, Object> record2) {
        if (record1 == null) {
            return record2;
        }
        if (record2 == null) {
            return record1;
        }
        
        Map<String, Object> merged = new LinkedHashMap<>(record1);
        
        for (Map.Entry<String, Object> entry : record2.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            
            // 如果原记录中该字段为空，使用新值
            if (value != null && !value.toString().isEmpty()) {
                Object existing = merged.get(key);
                if (existing == null || existing.toString().isEmpty()) {
                    merged.put(key, value);
                }
            }
        }
        
        return merged;
    }

    /**
     * 批量去重（支持大数据量，分批处理）
     * @param dataList 原始数据列表
     * @param keyFields 去重关键字段
     * @param strategy 去重策略
     * @param batchSize 批次大小
     * @return 去重后的数据列表
     */
    public List<Map<String, Object>> deduplicateBatch(List<Map<String, Object>> dataList,
                                                        List<String> keyFields,
                                                        Integer strategy,
                                                        int batchSize) {
        if (dataList == null || dataList.isEmpty()) {
            return new ArrayList<>();
        }
        
        if (dataList.size() <= batchSize) {
            return deduplicate(dataList, keyFields, strategy);
        }
        
        // 大数据量分批处理
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> allKeys = new HashSet<>();
        
        for (int i = 0; i < dataList.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, dataList.size());
            List<Map<String, Object>> batch = dataList.subList(i, endIndex);
            
            // 先去重批次内的数据
            List<Map<String, Object>> dedupedBatch = deduplicate(batch, keyFields, strategy);
            
            // 过滤掉已在之前批次中出现过的键
            List<Map<String, Object>> filteredBatch = new ArrayList<>();
            for (Map<String, Object> row : dedupedBatch) {
                String key = generateDedupKey(row, keyFields);
                if (key != null && !allKeys.contains(key)) {
                    allKeys.add(key);
                    filteredBatch.add(row);
                }
            }
            
            result.addAll(filteredBatch);
        }
        
        return result;
    }

    /**
     * 根据指定字段找出重复数据
     * @param dataList 原始数据列表
     * @param keyFields 去重关键字段
     * @return 重复数据列表（每个键对应重复的记录列表）
     */
    public Map<String, List<Map<String, Object>>> findDuplicates(List<Map<String, Object>> dataList,
                                                                   List<String> keyFields) {
        Map<String, List<Map<String, Object>>> duplicates = new LinkedHashMap<>();
        
        if (dataList == null || dataList.isEmpty() || keyFields == null || keyFields.isEmpty()) {
            return duplicates;
        }
        
        Map<String, List<Map<String, Object>>> keyToRecords = new LinkedHashMap<>();
        
        for (Map<String, Object> row : dataList) {
            String key = generateDedupKey(row, keyFields);
            if (key == null) {
                continue;
            }
            
            keyToRecords.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        
        // 只保留有重复的
        for (Map.Entry<String, List<Map<String, Object>>> entry : keyToRecords.entrySet()) {
            if (entry.getValue().size() > 1) {
                duplicates.put(entry.getKey(), entry.getValue());
            }
        }
        
        return duplicates;
    }
}
