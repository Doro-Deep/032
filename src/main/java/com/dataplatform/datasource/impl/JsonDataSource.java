package com.dataplatform.datasource.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.dataplatform.common.enums.DataSourceTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * JSON数据源实现
 * 支持 .json 格式的文件
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class JsonDataSource implements IDataSource {

    @Override
    public String getType() {
        return DataSourceTypeEnum.JSON.name();
    }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try {
            String filePath = config.getFilePath();
            if (StrUtil.isBlank(filePath)) {
                return false;
            }
            File file = new File(filePath);
            if (!file.exists() || !file.isFile()) {
                return false;
            }
            // 尝试解析JSON
            String content = FileUtil.readString(file, getCharset(config));
            Object json = JSON.parse(content);
            return json instanceof JSONArray || json instanceof JSONObject;
        } catch (Exception e) {
            log.error("测试JSON连接失败: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public List<String> getTableNames(DataSourceConfig config) {
        // JSON文件只有一个"表"，就是文件本身
        List<String> tableNames = new ArrayList<>();
        String filePath = config.getFilePath();
        if (StrUtil.isNotBlank(filePath)) {
            File file = new File(filePath);
            tableNames.add(file.getName());
        }
        return tableNames;
    }

    @Override
    public Map<String, String> getTableFields(DataSourceConfig config, String tableName) {
        Map<String, String> fields = new LinkedHashMap<>();
        String filePath = config.getFilePath();
        
        try {
            List<Map<String, Object>> dataList = readData(config, tableName, null);
            if (!dataList.isEmpty()) {
                Map<String, Object> sampleRow = dataList.get(0);
                for (Map.Entry<String, Object> entry : sampleRow.entrySet()) {
                    String type = "string";
                    Object value = entry.getValue();
                    if (value instanceof Integer || value instanceof Long || value instanceof Double) {
                        type = "number";
                    } else if (value instanceof Boolean) {
                        type = "boolean";
                    } else if (value instanceof JSONObject) {
                        type = "object";
                    } else if (value instanceof JSONArray) {
                        type = "array";
                    }
                    fields.put(entry.getKey(), type);
                }
            }
        } catch (Exception e) {
            log.error("获取JSON字段信息失败: {}", e.getMessage(), e);
            throw new BusinessException("获取字段信息失败: " + e.getMessage());
        }
        return fields;
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields) {
        return readData(config, tableName, fields, null);
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields, String filter) {
        List<Map<String, Object>> dataList = new ArrayList<>();
        String filePath = config.getFilePath();
        
        try {
            String content = FileUtil.readString(filePath, getCharset(config));
            Object json = JSON.parse(content);
            
            // 解析JSON
            List<Map<String, Object>> allData = new ArrayList<>();
            if (json instanceof JSONArray) {
                JSONArray jsonArray = (JSONArray) json;
                for (int i = 0; i < jsonArray.size(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    if (obj != null) {
                        allData.add(new LinkedHashMap<>(obj.getInnerMap()));
                    }
                }
            } else if (json instanceof JSONObject) {
                JSONObject jsonObj = (JSONObject) json;
                // 检查是否是单个对象还是包含数组的对象
                boolean foundArray = false;
                for (String key : jsonObj.keySet()) {
                    Object value = jsonObj.get(key);
                    if (value instanceof JSONArray) {
                        JSONArray jsonArray = (JSONArray) value;
                        for (int i = 0; i < jsonArray.size(); i++) {
                            JSONObject obj = jsonArray.getJSONObject(i);
                            if (obj != null) {
                                allData.add(new LinkedHashMap<>(obj.getInnerMap()));
                            }
                        }
                        foundArray = true;
                        break;
                    }
                }
                if (!foundArray) {
                    // 单个对象作为一条记录
                    allData.add(new LinkedHashMap<>(jsonObj.getInnerMap()));
                }
            }
            
            // 过滤数据
            for (Map<String, Object> row : allData) {
                if (matchesFilter(row, filter)) {
                    // 如果指定了字段列表，只保留指定字段
                    if (fields != null && !fields.isEmpty()) {
                        Map<String, Object> filteredRow = new LinkedHashMap<>();
                        for (String field : fields) {
                            filteredRow.put(field, row.get(field));
                        }
                        dataList.add(filteredRow);
                    } else {
                        dataList.add(row);
                    }
                }
            }
            
        } catch (Exception e) {
            log.error("读取JSON数据失败: {}", e.getMessage(), e);
            throw new BusinessException("读取数据失败: " + e.getMessage());
        }
        return dataList;
    }

    @Override
    public long writeData(DataSourceConfig config, String tableName, List<Map<String, Object>> data) {
        if (data == null || data.isEmpty()) {
            return 0;
        }
        
        String filePath = config.getFilePath();
        
        try {
            File file = new File(filePath);
            File parentDir = file.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }
            
            // 转换为JSONArray
            JSONArray jsonArray = new JSONArray();
            for (Map<String, Object> row : data) {
                jsonArray.add(new JSONObject(row));
            }
            
            // 写入文件（美化格式）
            String content = JSON.toJSONString(jsonArray, true);
            FileUtil.writeString(content, file, getCharset(config));
            
            return data.size();
            
        } catch (Exception e) {
            log.error("写入JSON数据失败: {}", e.getMessage(), e);
            throw new BusinessException("写入数据失败: " + e.getMessage());
        }
    }

    @Override
    public long updateData(DataSourceConfig config, String tableName, List<Map<String, Object>> data, String keyField) {
        throw new BusinessException("JSON数据源不支持增量更新操作");
    }

    @Override
    public long deleteData(DataSourceConfig config, String tableName, List<Object> keyValues, String keyField) {
        throw new BusinessException("JSON数据源不支持删除操作");
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName) {
        return getCount(config, tableName, null);
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName, String filter) {
        try {
            List<Map<String, Object>> dataList = readData(config, tableName, null, filter);
            return dataList.size();
        } catch (Exception e) {
            log.error("获取JSON记录数失败: {}", e.getMessage(), e);
            throw new BusinessException("获取记录数失败: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        // 不需要关闭
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取字符集
     */
    private Charset getCharset(DataSourceConfig config) {
        String encoding = config.getFileEncoding();
        if (StrUtil.isBlank(encoding)) {
            return StandardCharsets.UTF_8;
        }
        try {
            return Charset.forName(encoding);
        } catch (Exception e) {
            return StandardCharsets.UTF_8;
        }
    }

    /**
     * 检查行数据是否匹配过滤条件
     */
    private boolean matchesFilter(Map<String, Object> rowData, String filter) {
        if (StrUtil.isBlank(filter)) {
            return true;
        }
        String rowStr = rowData.values().toString();
        return rowStr.contains(filter);
    }
}
