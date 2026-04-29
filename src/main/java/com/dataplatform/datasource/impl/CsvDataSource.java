package com.dataplatform.datasource.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.dataplatform.common.enums.DataSourceTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * CSV数据源实现
 * 支持 .csv 格式的文件
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class CsvDataSource implements IDataSource {

    @Override
    public String getType() {
        return DataSourceTypeEnum.CSV.name();
    }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try {
            String filePath = config.getFilePath();
            if (StrUtil.isBlank(filePath)) {
                return false;
            }
            File file = new File(filePath);
            return file.exists() && file.isFile();
        } catch (Exception e) {
            log.error("测试CSV连接失败: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public List<String> getTableNames(DataSourceConfig config) {
        // CSV文件只有一个"表"，就是文件本身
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
        String encoding = getEncoding(config);
        char delimiter = getDelimiter(config);
        int headerRow = config.getHeaderRow() != null ? config.getHeaderRow() : 0;
        
        try (CSVReader reader = new CSVReaderBuilder(
                new InputStreamReader(new FileInputStream(filePath), encoding))
                .withSeparator(delimiter)
                .build()) {
            
            List<String[]> allLines = reader.readAll();
            if (allLines.isEmpty()) {
                return fields;
            }
            
            // 读取表头行
            if (headerRow < allLines.size()) {
                String[] headers = allLines.get(headerRow);
                for (int i = 0; i < headers.length; i++) {
                    String header = StrUtil.trimToEmpty(headers[i]);
                    if (StrUtil.isBlank(header)) {
                        header = "col_" + i;
                    }
                    fields.put(header, "string");
                }
            }
        } catch (Exception e) {
            log.error("获取CSV字段信息失败: {}", e.getMessage(), e);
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
        String encoding = getEncoding(config);
        char delimiter = getDelimiter(config);
        int headerRow = config.getHeaderRow() != null ? config.getHeaderRow() : 0;
        int dataStartRow = config.getDataStartRow() != null ? config.getDataStartRow() : (headerRow + 1);
        boolean hasHeader = config.getHasHeader() != null ? config.getHasHeader() : true;
        
        try (CSVReader reader = new CSVReaderBuilder(
                new InputStreamReader(new FileInputStream(filePath), encoding))
                .withSeparator(delimiter)
                .build()) {
            
            List<String[]> allLines = reader.readAll();
            if (allLines.isEmpty()) {
                return dataList;
            }
            
            // 读取表头
            List<String> headerFields = new ArrayList<>();
            if (hasHeader && headerRow < allLines.size()) {
                String[] headers = allLines.get(headerRow);
                for (int i = 0; i < headers.length; i++) {
                    String header = StrUtil.trimToEmpty(headers[i]);
                    if (StrUtil.isBlank(header)) {
                        header = "col_" + i;
                    }
                    headerFields.add(header);
                }
            }
            
            // 读取数据行
            for (int rowIdx = dataStartRow; rowIdx < allLines.size(); rowIdx++) {
                String[] row = allLines.get(rowIdx);
                if (row == null || row.length == 0) {
                    continue;
                }
                
                Map<String, Object> rowData = new LinkedHashMap<>();
                boolean isEmptyRow = true;
                
                for (int cellIdx = 0; cellIdx < row.length; cellIdx++) {
                    String fieldName;
                    if (hasHeader && cellIdx < headerFields.size()) {
                        fieldName = headerFields.get(cellIdx);
                    } else {
                        fieldName = "col_" + cellIdx;
                    }
                    
                    String value = StrUtil.trimToNull(row[cellIdx]);
                    rowData.put(fieldName, value);
                    
                    if (value != null) {
                        isEmptyRow = false;
                    }
                }
                
                // 过滤空行和符合条件的行
                if (!isEmptyRow && matchesFilter(rowData, filter)) {
                    // 如果指定了字段列表，只保留指定字段
                    if (fields != null && !fields.isEmpty()) {
                        Map<String, Object> filteredRow = new LinkedHashMap<>();
                        for (String field : fields) {
                            filteredRow.put(field, rowData.get(field));
                        }
                        dataList.add(filteredRow);
                    } else {
                        dataList.add(rowData);
                    }
                }
            }
        } catch (Exception e) {
            log.error("读取CSV数据失败: {}", e.getMessage(), e);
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
        String encoding = getEncoding(config);
        char delimiter = getDelimiter(config);
        boolean hasHeader = config.getHasHeader() != null ? config.getHasHeader() : true;
        
        File file = new File(filePath);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(new FileOutputStream(file), encoding),
                delimiter,
                CSVWriter.DEFAULT_QUOTE_CHARACTER,
                CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                CSVWriter.DEFAULT_LINE_END)) {
            
            // 获取字段顺序
            Map<String, Object> sampleRow = data.get(0);
            List<String> fields = new ArrayList<>(sampleRow.keySet());
            
            // 写入表头
            if (hasHeader) {
                writer.writeNext(fields.toArray(new String[0]));
            }
            
            // 写入数据
            for (Map<String, Object> rowData : data) {
                String[] row = new String[fields.size()];
                for (int i = 0; i < fields.size(); i++) {
                    Object value = rowData.get(fields.get(i));
                    row[i] = value != null ? value.toString() : "";
                }
                writer.writeNext(row);
            }
            
            return data.size();
            
        } catch (Exception e) {
            log.error("写入CSV数据失败: {}", e.getMessage(), e);
            throw new BusinessException("写入数据失败: " + e.getMessage());
        }
    }

    @Override
    public long updateData(DataSourceConfig config, String tableName, List<Map<String, Object>> data, String keyField) {
        throw new BusinessException("CSV数据源不支持增量更新操作");
    }

    @Override
    public long deleteData(DataSourceConfig config, String tableName, List<Object> keyValues, String keyField) {
        throw new BusinessException("CSV数据源不支持删除操作");
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName) {
        return getCount(config, tableName, null);
    }

    @Override
    public long getCount(DataSourceConfig config, String tableName, String filter) {
        String filePath = config.getFilePath();
        String encoding = getEncoding(config);
        char delimiter = getDelimiter(config);
        int dataStartRow = config.getDataStartRow() != null ? config.getDataStartRow() : 1;
        
        try (CSVReader reader = new CSVReaderBuilder(
                new InputStreamReader(new FileInputStream(filePath), encoding))
                .withSeparator(delimiter)
                .build()) {
            
            List<String[]> allLines = reader.readAll();
            if (allLines.size() <= dataStartRow) {
                return 0;
            }
            
            if (filter == null) {
                return allLines.size() - dataStartRow;
            }
            
            // 带过滤条件
            long count = 0;
            for (int rowIdx = dataStartRow; rowIdx < allLines.size(); rowIdx++) {
                String[] row = allLines.get(rowIdx);
                if (row == null) {
                    continue;
                }
                
                Map<String, Object> rowData = new LinkedHashMap<>();
                for (int cellIdx = 0; cellIdx < row.length; cellIdx++) {
                    rowData.put("col_" + cellIdx, row[cellIdx]);
                }
                
                if (matchesFilter(rowData, filter)) {
                    count++;
                }
            }
            return count;
            
        } catch (Exception e) {
            log.error("获取CSV记录数失败: {}", e.getMessage(), e);
            throw new BusinessException("获取记录数失败: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        // 不需要关闭
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取文件编码
     */
    private String getEncoding(DataSourceConfig config) {
        String encoding = config.getFileEncoding();
        if (StrUtil.isBlank(encoding)) {
            encoding = StandardCharsets.UTF_8.name();
        }
        return encoding;
    }

    /**
     * 获取分隔符
     */
    private char getDelimiter(DataSourceConfig config) {
        String delimiter = config.getDelimiter();
        if (StrUtil.isBlank(delimiter)) {
            return CSVWriter.DEFAULT_SEPARATOR;
        }
        return delimiter.charAt(0);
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
