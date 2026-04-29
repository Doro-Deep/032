package com.dataplatform.datasource.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.dataplatform.common.enums.DataSourceTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.*;

/**
 * Excel数据源实现
 * 支持 .xlsx 和 .xls 格式的Excel文件
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class ExcelDataSource implements IDataSource {

    @Override
    public String getType() {
        return DataSourceTypeEnum.EXCEL.name();
    }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try {
            String filePath = config.getFilePath();
            if (StrUtil.isBlank(filePath)) {
                return false;
            }
            File file = new File(filePath);
            return file.exists() && file.isFile() && isExcelFile(filePath);
        } catch (Exception e) {
            log.error("测试Excel连接失败: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public List<String> getTableNames(DataSourceConfig config) {
        List<String> sheetNames = new ArrayList<>();
        String filePath = config.getFilePath();
        
        try (Workbook workbook = getWorkbook(filePath)) {
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                sheetNames.add(workbook.getSheetName(i));
            }
        } catch (Exception e) {
            log.error("获取Excel工作表名失败: {}", e.getMessage(), e);
            throw new BusinessException("获取工作表名失败: " + e.getMessage());
        }
        return sheetNames;
    }

    @Override
    public Map<String, String> getTableFields(DataSourceConfig config, String sheetName) {
        Map<String, String> fields = new LinkedHashMap<>();
        String filePath = config.getFilePath();
        int headerRow = config.getHeaderRow() != null ? config.getHeaderRow() : 0;
        
        try (Workbook workbook = getWorkbook(filePath)) {
            Sheet sheet = getSheet(workbook, sheetName, config.getSheetName());
            if (sheet == null) {
                throw new BusinessException("工作表不存在: " + sheetName);
            }
            
            Row headerRowObj = sheet.getRow(headerRow);
            if (headerRowObj == null) {
                return fields;
            }
            
            for (int i = 0; i < headerRowObj.getLastCellNum(); i++) {
                Cell cell = headerRowObj.getCell(i);
                String fieldName = getCellValueAsString(cell);
                if (StrUtil.isNotBlank(fieldName)) {
                    fields.put(fieldName, "string");
                }
            }
        } catch (Exception e) {
            log.error("获取Excel字段信息失败: {}", e.getMessage(), e);
            throw new BusinessException("获取字段信息失败: " + e.getMessage());
        }
        return fields;
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String sheetName, List<String> fields) {
        return readData(config, sheetName, fields, null);
    }

    @Override
    public List<Map<String, Object>> readData(DataSourceConfig config, String sheetName, List<String> fields, String filter) {
        List<Map<String, Object>> dataList = new ArrayList<>();
        String filePath = config.getFilePath();
        int headerRow = config.getHeaderRow() != null ? config.getHeaderRow() : 0;
        int dataStartRow = config.getDataStartRow() != null ? config.getDataStartRow() : (headerRow + 1);
        boolean hasHeader = config.getHasHeader() != null ? config.getHasHeader() : true;
        
        try (Workbook workbook = getWorkbook(filePath)) {
            Sheet sheet = getSheet(workbook, sheetName, config.getSheetName());
            if (sheet == null) {
                throw new BusinessException("工作表不存在: " + sheetName);
            }
            
            // 读取表头
            List<String> headerFields = new ArrayList<>();
            if (hasHeader) {
                Row headerRowObj = sheet.getRow(headerRow);
                if (headerRowObj != null) {
                    for (int i = 0; i < headerRowObj.getLastCellNum(); i++) {
                        Cell cell = headerRowObj.getCell(i);
                        String fieldName = getCellValueAsString(cell);
                        headerFields.add(StrUtil.isNotBlank(fieldName) ? fieldName : "col_" + i);
                    }
                }
            }
            
            // 读取数据行
            int lastRowNum = sheet.getLastRowNum();
            for (int rowIdx = dataStartRow; rowIdx <= lastRowNum; rowIdx++) {
                Row row = sheet.getRow(rowIdx);
                if (row == null) {
                    continue;
                }
                
                Map<String, Object> rowData = new LinkedHashMap<>();
                boolean isEmptyRow = true;
                
                for (int cellIdx = 0; cellIdx < row.getLastCellNum(); cellIdx++) {
                    Cell cell = row.getCell(cellIdx);
                    String fieldName;
                    
                    if (hasHeader && cellIdx < headerFields.size()) {
                        fieldName = headerFields.get(cellIdx);
                    } else {
                        fieldName = "col_" + cellIdx;
                    }
                    
                    Object value = getCellValue(cell);
                    rowData.put(fieldName, value);
                    
                    if (value != null && StrUtil.isNotBlank(value.toString())) {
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
            log.error("读取Excel数据失败: {}", e.getMessage(), e);
            throw new BusinessException("读取数据失败: " + e.getMessage());
        }
        return dataList;
    }

    @Override
    public long writeData(DataSourceConfig config, String sheetName, List<Map<String, Object>> data) {
        if (data == null || data.isEmpty()) {
            return 0;
        }
        
        String filePath = config.getFilePath();
        int headerRow = config.getHeaderRow() != null ? config.getHeaderRow() : 0;
        int dataStartRow = config.getDataStartRow() != null ? config.getDataStartRow() : (headerRow + 1);
        boolean hasHeader = config.getHasHeader() != null ? config.getHasHeader() : true;
        
        Workbook workbook = null;
        FileOutputStream fos = null;
        
        try {
            File file = new File(filePath);
            boolean fileExists = file.exists();
            
            if (fileExists) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    workbook = isXlsxFile(filePath) ? new XSSFWorkbook(fis) : new HSSFWorkbook(fis);
                }
            } else {
                workbook = isXlsxFile(filePath) ? new XSSFWorkbook() : new HSSFWorkbook();
            }
            
            // 获取或创建工作表
            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                sheet = workbook.createSheet(sheetName);
            }
            
            // 获取字段顺序
            Map<String, Object> sampleRow = data.get(0);
            List<String> fields = new ArrayList<>(sampleRow.keySet());
            
            // 写入表头
            if (hasHeader) {
                Row headerRowObj = sheet.getRow(headerRow);
                if (headerRowObj == null) {
                    headerRowObj = sheet.createRow(headerRow);
                }
                for (int i = 0; i < fields.size(); i++) {
                    Cell cell = headerRowObj.createCell(i);
                    cell.setCellValue(fields.get(i));
                }
            }
            
            // 写入数据
            int currentRow = dataStartRow;
            for (Map<String, Object> rowData : data) {
                Row row = sheet.getRow(currentRow);
                if (row == null) {
                    row = sheet.createRow(currentRow);
                }
                
                for (int i = 0; i < fields.size(); i++) {
                    String field = fields.get(i);
                    Object value = rowData.get(field);
                    Cell cell = row.createCell(i);
                    setCellValue(cell, value);
                }
                currentRow++;
            }
            
            // 自动调整列宽
            for (int i = 0; i < fields.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            
            // 保存文件
            File parentDir = file.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }
            
            fos = new FileOutputStream(file);
            workbook.write(fos);
            
            return data.size();
            
        } catch (Exception e) {
            log.error("写入Excel数据失败: {}", e.getMessage(), e);
            throw new BusinessException("写入数据失败: " + e.getMessage());
        } finally {
            try {
                if (fos != null) fos.close();
                if (workbook != null) workbook.close();
            } catch (Exception e) {
                log.error("关闭Excel资源失败: {}", e.getMessage());
            }
        }
    }

    @Override
    public long updateData(DataSourceConfig config, String tableName, List<Map<String, Object>> data, String keyField) {
        // Excel不支持按条件更新，使用覆写方式
        throw new BusinessException("Excel数据源不支持增量更新操作");
    }

    @Override
    public long deleteData(DataSourceConfig config, String tableName, List<Object> keyValues, String keyField) {
        // Excel不支持按条件删除
        throw new BusinessException("Excel数据源不支持删除操作");
    }

    @Override
    public long getCount(DataSourceConfig config, String sheetName) {
        return getCount(config, sheetName, null);
    }

    @Override
    public long getCount(DataSourceConfig config, String sheetName, String filter) {
        String filePath = config.getFilePath();
        int dataStartRow = config.getDataStartRow() != null ? config.getDataStartRow() : 1;
        
        try (Workbook workbook = getWorkbook(filePath)) {
            Sheet sheet = getSheet(workbook, sheetName, config.getSheetName());
            if (sheet == null) {
                return 0;
            }
            
            long count = 0;
            int lastRowNum = sheet.getLastRowNum();
            
            if (filter == null) {
                return Math.max(0, lastRowNum - dataStartRow + 1);
            }
            
            // 带过滤条件，需要逐行检查
            for (int rowIdx = dataStartRow; rowIdx <= lastRowNum; rowIdx++) {
                Row row = sheet.getRow(rowIdx);
                if (row == null) {
                    continue;
                }
                
                Map<String, Object> rowData = new LinkedHashMap<>();
                for (int cellIdx = 0; cellIdx < row.getLastCellNum(); cellIdx++) {
                    Cell cell = row.getCell(cellIdx);
                    rowData.put("col_" + cellIdx, getCellValue(cell));
                }
                
                if (matchesFilter(rowData, filter)) {
                    count++;
                }
            }
            return count;
            
        } catch (Exception e) {
            log.error("获取Excel记录数失败: {}", e.getMessage(), e);
            throw new BusinessException("获取记录数失败: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        // 不需要关闭
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取Workbook对象
     */
    private Workbook getWorkbook(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new BusinessException("文件不存在: " + filePath);
        }
        FileInputStream fis = new FileInputStream(file);
        Workbook workbook = isXlsxFile(filePath) ? new XSSFWorkbook(fis) : new HSSFWorkbook(fis);
        fis.close();
        return workbook;
    }

    /**
     * 获取Sheet
     */
    private Sheet getSheet(Workbook workbook, String sheetName, String defaultSheetName) {
        if (StrUtil.isNotBlank(sheetName)) {
            return workbook.getSheet(sheetName);
        }
        if (StrUtil.isNotBlank(defaultSheetName)) {
            return workbook.getSheet(defaultSheetName);
        }
        return workbook.getSheetAt(0);
    }

    /**
     * 判断是否是XLSX文件
     */
    private boolean isXlsxFile(String filePath) {
        return filePath.toLowerCase().endsWith(".xlsx");
    }

    /**
     * 判断是否是Excel文件
     */
    private boolean isExcelFile(String filePath) {
        String lowerPath = filePath.toLowerCase();
        return lowerPath.endsWith(".xlsx") || lowerPath.endsWith(".xls");
    }

    /**
     * 获取单元格值
     */
    private Object getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue();
                }
                double value = cell.getNumericCellValue();
                if (value == Math.floor(value)) {
                    return (long) value;
                }
                return value;
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                try {
                    return cell.getStringCellValue();
                } catch (Exception e) {
                    try {
                        return cell.getNumericCellValue();
                    } catch (Exception ex) {
                        return null;
                    }
                }
            case BLANK:
            case ERROR:
            default:
                return null;
        }
    }

    /**
     * 获取单元格值为字符串
     */
    private String getCellValueAsString(Cell cell) {
        Object value = getCellValue(cell);
        return value != null ? value.toString() : "";
    }

    /**
     * 设置单元格值
     */
    private void setCellValue(Cell cell, Object value) {
        if (value == null) {
            cell.setBlank();
        } else if (value instanceof String) {
            cell.setCellValue((String) value);
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else if (value instanceof java.util.Date) {
            cell.setCellValue((java.util.Date) value);
        } else if (value instanceof java.time.LocalDateTime) {
            cell.setCellValue((java.time.LocalDateTime) value);
        } else {
            cell.setCellValue(value.toString());
        }
    }

    /**
     * 检查行数据是否匹配过滤条件
     * 简单实现：支持 key=value 格式的条件
     */
    private boolean matchesFilter(Map<String, Object> rowData, String filter) {
        if (StrUtil.isBlank(filter)) {
            return true;
        }
        
        // 简单实现：检查是否包含指定关键词
        String rowStr = rowData.values().toString();
        return rowStr.contains(filter);
    }
}
