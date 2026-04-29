package com.dataplatform.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.entity.CleanRule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 数据清洗服务
 * 提供数据清洗、转换、标准化等功能
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class DataCleanService {

    /**
     * 批量清洗数据
     * @param dataList 原始数据列表
     * @param cleanRules 清洗规则列表
     * @return 清洗后的数据列表
     */
    public List<Map<String, Object>> cleanData(List<Map<String, Object>> dataList, 
                                                 List<CleanRule> cleanRules) {
        if (dataList == null || dataList.isEmpty()) {
            return new ArrayList<>();
        }
        if (cleanRules == null || cleanRules.isEmpty()) {
            return dataList;
        }
        
        // 按执行顺序排序
        cleanRules.sort(Comparator.comparingInt(CleanRule::getExecuteOrder));
        
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Map<String, Object> row : dataList) {
            Map<String, Object> cleanedRow = new LinkedHashMap<>(row);
            boolean valid = true;
            
            for (CleanRule rule : cleanRules) {
                if (!Boolean.TRUE.equals(rule.getEnabled())) {
                    continue;
                }
                
                try {
                    boolean continueProcessing = applyRule(cleanedRow, rule);
                    if (!continueProcessing) {
                        valid = false;
                        break;
                    }
                } catch (Exception e) {
                    log.error("应用清洗规则失败，规则ID: {}, 错误: {}", rule.getId(), e.getMessage(), e);
                    
                    // 根据错误处理策略处理
                    if (rule.getErrorStrategy() != null) {
                        switch (rule.getErrorStrategy()) {
                            case 1: // 忽略继续
                                break;
                            case 2: // 终止执行
                                valid = false;
                                break;
                            case 3: // 使用默认值
                                if (rule.getDefaultValue() != null) {
                                    List<String> targetFields = parseFields(rule.getTargetFields());
                                    for (String field : targetFields) {
                                        cleanedRow.put(field, rule.getDefaultValue());
                                    }
                                }
                                break;
                            default:
                                break;
                        }
                    }
                }
            }
            
            if (valid) {
                result.add(cleanedRow);
            }
        }
        
        log.info("数据清洗完成，原始数据量: {}, 清洗后数据量: {}", dataList.size(), result.size());
        return result;
    }

    /**
     * 应用单条清洗规则
     * @param row 数据行
     * @param rule 清洗规则
     * @return 是否继续处理此条数据
     */
    private boolean applyRule(Map<String, Object> row, CleanRule rule) {
        Integer ruleType = rule.getRuleType();
        if (ruleType == null) {
            return true;
        }
        
        switch (ruleType) {
            case 1: // 字段过滤
                return applyFieldFilter(row, rule);
            case 2: // 数据转换
                return applyDataTransform(row, rule);
            case 3: // 数据过滤（记录级别）
                return applyRecordFilter(row, rule);
            case 4: // 数据填充
                return applyDataFill(row, rule);
            case 5: // 数据标准化
                return applyDataNormalize(row, rule);
            case 6: // 自定义脚本
                return applyCustomScript(row, rule);
            default:
                return true;
        }
    }

    /**
     * 字段过滤：移除指定字段
     */
    private boolean applyFieldFilter(Map<String, Object> row, CleanRule rule) {
        List<String> targetFields = parseFields(rule.getTargetFields());
        for (String field : targetFields) {
            row.remove(field);
        }
        return true;
    }

    /**
     * 数据转换：类型转换、格式转换
     */
    private boolean applyDataTransform(Map<String, Object> row, CleanRule rule) {
        List<String> targetFields = parseFields(rule.getTargetFields());
        String transformRuleJson = rule.getTransformRule();
        
        if (transformRuleJson == null || transformRuleJson.isEmpty()) {
            return true;
        }
        
        JSONObject transformRule = JSON.parseObject(transformRuleJson);
        
        for (String field : targetFields) {
            Object value = row.get(field);
            if (value == null) {
                continue;
            }
            
            // 日期格式转换
            String fromFormat = transformRule.getString("fromFormat");
            String toFormat = transformRule.getString("toFormat");
            
            if (fromFormat != null && toFormat != null) {
                try {
                    SimpleDateFormat fromSdf = new SimpleDateFormat(fromFormat);
                    Date date = fromSdf.parse(value.toString());
                    SimpleDateFormat toSdf = new SimpleDateFormat(toFormat);
                    row.put(field, toSdf.format(date));
                } catch (ParseException e) {
                    log.debug("日期转换失败: {}", value);
                }
            }
            
            // 类型转换
            String toType = transformRule.getString("toType");
            if (toType != null) {
                switch (toType.toLowerCase()) {
                    case "string":
                        row.put(field, value.toString());
                        break;
                    case "integer":
                        try {
                            row.put(field, Integer.parseInt(value.toString()));
                        } catch (NumberFormatException e) {
                            log.debug("整数转换失败: {}", value);
                        }
                        break;
                    case "long":
                        try {
                            row.put(field, Long.parseLong(value.toString()));
                        } catch (NumberFormatException e) {
                            log.debug("长整数转换失败: {}", value);
                        }
                        break;
                    case "double":
                        try {
                            row.put(field, Double.parseDouble(value.toString()));
                        } catch (NumberFormatException e) {
                            log.debug("浮点数转换失败: {}", value);
                        }
                        break;
                    case "boolean":
                        row.put(field, Boolean.parseBoolean(value.toString()));
                        break;
                    default:
                        break;
                }
            }
        }
        
        return true;
    }

    /**
     * 数据过滤：根据条件过滤记录
     */
    private boolean applyRecordFilter(Map<String, Object> row, CleanRule rule) {
        String filterConditionJson = rule.getFilterCondition();
        if (filterConditionJson == null || filterConditionJson.isEmpty()) {
            return true;
        }
        
        JSONObject condition = JSON.parseObject(filterConditionJson);
        String field = condition.getString("field");
        String operator = condition.getString("operator");
        String value = condition.getString("value");
        
        if (field == null || operator == null) {
            return true;
        }
        
        Object rowValue = row.get(field);
        String rowValueStr = rowValue != null ? rowValue.toString() : "";
        
        boolean matches = evaluateCondition(rowValueStr, operator, value);
        
        // 根据操作符决定是否保留记录
        // 比如：operator=gt（大于），如果不匹配则过滤掉
        // 这里简化处理：匹配返回true（保留），不匹配返回false（过滤）
        return matches;
    }

    /**
     * 数据填充：填充空值
     */
    private boolean applyDataFill(Map<String, Object> row, CleanRule rule) {
        List<String> targetFields = parseFields(rule.getTargetFields());
        String defaultValue = rule.getDefaultValue();
        Integer defaultValueType = rule.getDefaultValueType();
        
        for (String field : targetFields) {
            Object value = row.get(field);
            if (value == null || (value instanceof String && ((String) value).isEmpty())) {
                Object convertedValue = convertValue(defaultValue, defaultValueType);
                row.put(field, convertedValue);
            }
        }
        
        return true;
    }

    /**
     * 数据标准化：统一格式
     */
    private boolean applyDataNormalize(Map<String, Object> row, CleanRule rule) {
        List<String> targetFields = parseFields(rule.getTargetFields());
        String regexPattern = rule.getRegexPattern();
        String replacement = rule.getReplacement();
        
        for (String field : targetFields) {
            Object value = row.get(field);
            if (value == null) {
                continue;
            }
            
            String strValue = value.toString();
            
            // 去除空白
            strValue = strValue.trim();
            
            // 正则替换
            if (regexPattern != null && !regexPattern.isEmpty()) {
                try {
                    Pattern pattern = Pattern.compile(regexPattern);
                    Matcher matcher = pattern.matcher(strValue);
                    if (matcher.find()) {
                        if (replacement != null) {
                            strValue = matcher.replaceAll(replacement);
                        }
                    }
                } catch (Exception e) {
                    log.debug("正则替换失败: {}", e.getMessage());
                }
            }
            
            row.put(field, strValue);
        }
        
        return true;
    }

    /**
     * 自定义脚本：执行自定义逻辑
     */
    private boolean applyCustomScript(Map<String, Object> row, CleanRule rule) {
        String customScript = rule.getCustomScript();
        if (customScript == null || customScript.isEmpty()) {
            return true;
        }
        
        // 简化实现：这里只处理简单的字符串操作
        // 实际生产环境可以使用Groovy脚本引擎
        
        // 示例脚本逻辑：
        // return value.trim()
        // return value.toUpperCase()
        // return value != null ? value : 'default'
        
        List<String> targetFields = parseFields(rule.getTargetFields());
        
        for (String field : targetFields) {
            Object value = row.get(field);
            String valueStr = value != null ? value.toString() : "";
            
            // 简单的脚本解析
            if (customScript.contains("trim()")) {
                valueStr = valueStr.trim();
            }
            if (customScript.contains("toUpperCase()")) {
                valueStr = valueStr.toUpperCase();
            }
            if (customScript.contains("toLowerCase()")) {
                valueStr = valueStr.toLowerCase();
            }
            
            row.put(field, valueStr);
        }
        
        return true;
    }

    /**
     * 解析字段列表
     */
    private List<String> parseFields(String fieldsStr) {
        List<String> fields = new ArrayList<>();
        if (fieldsStr == null || fieldsStr.isEmpty()) {
            return fields;
        }
        
        for (String field : fieldsStr.split(",")) {
            field = field.trim();
            if (!field.isEmpty()) {
                fields.add(field);
            }
        }
        
        return fields;
    }

    /**
     * 转换值类型
     */
    private Object convertValue(String value, Integer type) {
        if (value == null) {
            return null;
        }
        
        if (type == null) {
            return value;
        }
        
        switch (type) {
            case 1: // 字符串
                return value;
            case 2: // 数字
                try {
                    return Long.parseLong(value);
                } catch (NumberFormatException e) {
                    try {
                        return Double.parseDouble(value);
                    } catch (NumberFormatException ex) {
                        return 0;
                    }
                }
            case 3: // 布尔
                return Boolean.parseBoolean(value);
            case 4: // 日期
                return value;
            case 5: // 空值
                return null;
            default:
                return value;
        }
    }

    /**
     * 评估条件
     */
    private boolean evaluateCondition(String value, String operator, String compareValue) {
        if (operator == null) {
            return true;
        }
        
        operator = operator.toLowerCase();
        
        switch (operator) {
            case "eq":
            case "=":
            case "==":
                return Objects.equals(value, compareValue);
            case "ne":
            case "!=":
            case "<>":
                return !Objects.equals(value, compareValue);
            case "gt":
            case ">":
                return compareNumeric(value, compareValue) > 0;
            case "gte":
            case ">=":
                return compareNumeric(value, compareValue) >= 0;
            case "lt":
            case "<":
                return compareNumeric(value, compareValue) < 0;
            case "lte":
            case "<=":
                return compareNumeric(value, compareValue) <= 0;
            case "contains":
                return value != null && value.contains(compareValue);
            case "startswith":
                return value != null && value.startsWith(compareValue);
            case "endswith":
                return value != null && value.endsWith(compareValue);
            case "isnull":
            case "is_empty":
                return value == null || value.isEmpty();
            case "notnull":
            case "not_empty":
                return value != null && !value.isEmpty();
            case "regex":
                return value != null && Pattern.matches(compareValue, value);
            default:
                return true;
        }
    }

    /**
     * 比较数值
     */
    private int compareNumeric(String value1, String value2) {
        try {
            Double d1 = Double.parseDouble(value1);
            Double d2 = Double.parseDouble(value2);
            return d1.compareTo(d2);
        } catch (NumberFormatException e) {
            // 不是数字，按字符串比较
            if (value1 == null) value1 = "";
            if (value2 == null) value2 = "";
            return value1.compareTo(value2);
        }
    }
}
