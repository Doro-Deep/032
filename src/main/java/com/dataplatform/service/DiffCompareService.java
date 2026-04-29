package com.dataplatform.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.dataplatform.common.exception.BusinessException;
import com.dataplatform.datasource.DataSourceFactory;
import com.dataplatform.datasource.IDataSource;
import com.dataplatform.entity.DataSourceConfig;
import com.dataplatform.entity.DiffReport;
import com.dataplatform.mapper.DataSourceConfigMapper;
import com.dataplatform.mapper.DiffReportMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 数据差异对比服务
 * 提供数据差异对比、导出等功能
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class DiffCompareService {

    @Autowired
    private DataSourceFactory dataSourceFactory;

    @Autowired
    private DataSourceConfigMapper dataSourceConfigMapper;

    @Autowired
    private DiffReportMapper diffReportMapper;

    @Value("${file.upload.path:./exports/}")
    private String exportPath;

    /**
     * 删除差异报告
     * 
     * @param reportId 报告ID
     */
    public void deleteReport(Long reportId) {
        log.info("删除差异报告: {}", reportId);
        
        // 1. 存在性检查
        DiffReport report = diffReportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException("报告不存在: " + reportId);
        }
        
        // 2. 引用检查：检查是否有其他表引用该报告
        // 目前没有表引用差异报告，如果后续有需要在这里添加检查
        
        // 3. 删除关联的导出文件（如果存在）
        if (StrUtil.isNotBlank(report.getExportFilePath())) {
            try {
                File exportFile = new File(report.getExportFilePath());
                if (exportFile.exists()) {
                    boolean deleted = exportFile.delete();
                    if (deleted) {
                        log.info("已删除关联的导出文件: {}", report.getExportFilePath());
                    } else {
                        log.warn("删除导出文件失败: {}", report.getExportFilePath());
                    }
                }
            } catch (Exception e) {
                log.error("删除导出文件时发生异常: {}", e.getMessage());
                // 不抛出异常，继续删除数据库记录
            }
        }
        
        // 4. 执行删除（逻辑删除，因为使用了@TableLogic）
        diffReportMapper.deleteById(reportId);
        
        log.info("差异报告删除成功: {}", reportId);
    }

    /**
     * 根据ID获取报告（包含存在性检查）
     * 
     * @param reportId 报告ID
     * @return 报告实体
     */
    public DiffReport getReportById(Long reportId) {
        if (reportId == null) {
            throw new BusinessException("报告ID不能为空");
        }
        
        DiffReport report = diffReportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException("报告不存在: " + reportId);
        }
        
        return report;
    }

    /**
     * 执行数据差异对比
     * @param request 对比请求
     * @return 对比报告
     */
    public DiffReport compare(DiffCompareRequest request) {
        log.info("开始数据差异对比: {} vs {}", request.getLeftDataSourceId(), request.getRightDataSourceId());
        
        // 1. 验证参数
        if (request.getLeftDataSourceId() == null || request.getRightDataSourceId() == null) {
            throw new BusinessException("请选择两个数据源");
        }
        if (StrUtil.isBlank(request.getLeftTableName()) || StrUtil.isBlank(request.getRightTableName())) {
            throw new BusinessException("请选择表名");
        }
        if (StrUtil.isBlank(request.getPrimaryKeyField())) {
            throw new BusinessException("请指定主键字段");
        }
        
        // 2. 查询数据源配置
        DataSourceConfig leftConfig = dataSourceConfigMapper.selectById(request.getLeftDataSourceId());
        DataSourceConfig rightConfig = dataSourceConfigMapper.selectById(request.getRightDataSourceId());
        
        if (leftConfig == null || rightConfig == null) {
            throw new BusinessException("数据源不存在");
        }
        
        // 3. 创建报告
        DiffReport report = new DiffReport();
        report.setReportNo(generateReportNo());
        report.setTaskName(request.getTaskName() != null ? request.getTaskName() : "数据差异对比");
        report.setLeftDataSourceId(request.getLeftDataSourceId());
        report.setLeftDataSourceName(leftConfig.getSourceName());
        report.setLeftTableName(request.getLeftTableName());
        report.setRightDataSourceId(request.getRightDataSourceId());
        report.setRightDataSourceName(rightConfig.getSourceName());
        report.setRightTableName(request.getRightTableName());
        report.setPrimaryKeyField(request.getPrimaryKeyField());
        report.setCompareFields(request.getCompareFields());
        report.setIgnoreFields(request.getIgnoreFields());
        report.setFilterCondition(request.getFilterCondition());
        report.setStatus(1); // 进行中
        report.setStartTime(LocalDateTime.now());
        report.setExported(false);
        report.setDeleted(0);
        report.setCreateTime(LocalDateTime.now());
        report.setUpdateTime(LocalDateTime.now());
        
        diffReportMapper.insert(report);
        
        try {
            // 4. 获取数据源实现
            IDataSource leftDataSource = dataSourceFactory.getDataSource(leftConfig.getSourceType());
            IDataSource rightDataSource = dataSourceFactory.getDataSource(rightConfig.getSourceType());
            
            // 5. 读取数据
            log.info("读取左侧数据...");
            List<Map<String, Object>> leftData = leftDataSource.readData(
                    leftConfig, 
                    request.getLeftTableName(), 
                    null,
                    request.getFilterCondition()
            );
            report.setLeftTotalCount((long) leftData.size());
            diffReportMapper.updateById(report);
            
            log.info("读取右侧数据...");
            List<Map<String, Object>> rightData = rightDataSource.readData(
                    rightConfig, 
                    request.getRightTableName(), 
                    null,
                    request.getFilterCondition()
            );
            report.setRightTotalCount((long) rightData.size());
            diffReportMapper.updateById(report);
            
            // 6. 构建索引
            log.info("构建数据索引...");
            Map<Object, Map<String, Object>> leftIndex = buildIndex(leftData, request.getPrimaryKeyField());
            Map<Object, Map<String, Object>> rightIndex = buildIndex(rightData, request.getPrimaryKeyField());
            
            // 7. 对比数据
            log.info("开始对比数据...");
            List<DiffRecord> diffRecords = compareData(
                    leftIndex, 
                    rightIndex, 
                    request.getPrimaryKeyField(),
                    request.getCompareFields(),
                    request.getIgnoreFields()
            );
            
            // 8. 统计结果
            long sourceOnlyCount = diffRecords.stream()
                    .filter(r -> "SOURCE_ONLY".equals(r.getType()))
                    .count();
            long targetOnlyCount = diffRecords.stream()
                    .filter(r -> "TARGET_ONLY".equals(r.getType()))
                    .count();
            long diffCount = diffRecords.stream()
                    .filter(r -> "DIFFERENT".equals(r.getType()))
                    .count();
            long sameCount = diffRecords.stream()
                    .filter(r -> "SAME".equals(r.getType()))
                    .count();
            
            report.setSourceOnlyCount(sourceOnlyCount);
            report.setTargetOnlyCount(targetOnlyCount);
            report.setDiffCount(diffCount);
            report.setSameCount(sameCount);
            report.setTotalDiffCount(sourceOnlyCount + targetOnlyCount + diffCount);
            report.setStatus(2); // 完成
            report.setEndTime(LocalDateTime.now());
            report.setDuration(System.currentTimeMillis() - report.getStartTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            
            diffReportMapper.updateById(report);
            
            log.info("数据对比完成，差异记录数: {}", report.getTotalDiffCount());
            
            return report;
            
        } catch (Exception e) {
            log.error("数据对比失败: {}", e.getMessage(), e);
            report.setStatus(3); // 失败
            report.setErrorMessage(e.getMessage());
            report.setEndTime(LocalDateTime.now());
            diffReportMapper.updateById(report);
            
            throw new BusinessException("数据对比失败: " + e.getMessage());
        }
    }

    /**
     * 导出差异报告
     */
    public String exportReport(Long reportId, Integer format) throws Exception {
        DiffReport report = diffReportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException("报告不存在");
        }
        
        if (report.getStatus() != 2) {
            throw new BusinessException("报告未完成或已失败");
        }
        
        String fileName;
        String filePath;
        
        if (format == null) {
            format = 1; // 默认Excel
        }
        
        switch (format) {
            case 1: // Excel
                fileName = "diff_report_" + report.getReportNo() + ".xlsx";
                filePath = exportToExcel(report, fileName);
                break;
            case 2: // CSV
                fileName = "diff_report_" + report.getReportNo() + ".csv";
                filePath = exportToCsv(report, fileName);
                break;
            case 3: // JSON
                fileName = "diff_report_" + report.getReportNo() + ".json";
                filePath = exportToJson(report, fileName);
                break;
            default:
                throw new BusinessException("不支持的导出格式");
        }
        
        // 更新报告导出状态
        report.setExported(true);
        report.setExportFilePath(filePath);
        report.setExportFormat(format);
        report.setExportTime(LocalDateTime.now());
        diffReportMapper.updateById(report);
        
        return filePath;
    }

    /**
     * 构建数据索引
     */
    private Map<Object, Map<String, Object>> buildIndex(List<Map<String, Object>> data, String keyField) {
        Map<Object, Map<String, Object>> index = new LinkedHashMap<>();
        
        for (Map<String, Object> row : data) {
            Object key = row.get(keyField);
            if (key != null) {
                index.put(key, row);
            }
        }
        
        return index;
    }

    /**
     * 对比数据
     */
    private List<DiffRecord> compareData(
            Map<Object, Map<String, Object>> leftIndex,
            Map<Object, Map<String, Object>> rightIndex,
            String keyField,
            String compareFieldsStr,
            String ignoreFieldsStr) {
        
        List<DiffRecord> records = new ArrayList<>();
        
        Set<Object> allKeys = new HashSet<>();
        allKeys.addAll(leftIndex.keySet());
        allKeys.addAll(rightIndex.keySet());
        
        List<String> compareFields = parseFields(compareFieldsStr);
        List<String> ignoreFields = parseFields(ignoreFieldsStr);
        
        for (Object key : allKeys) {
            Map<String, Object> leftRow = leftIndex.get(key);
            Map<String, Object> rightRow = rightIndex.get(key);
            
            DiffRecord record = new DiffRecord();
            record.setKey(key);
            
            if (leftRow != null && rightRow == null) {
                // 源有目标无
                record.setType("SOURCE_ONLY");
                record.setLeftData(leftRow);
                records.add(record);
            } else if (leftRow == null && rightRow != null) {
                // 目标有源无
                record.setType("TARGET_ONLY");
                record.setRightData(rightRow);
                records.add(record);
            } else if (leftRow != null) {
                // 两边都有，比较字段
                boolean isSame = compareRows(leftRow, rightRow, compareFields, ignoreFields);
                
                if (isSame) {
                    record.setType("SAME");
                } else {
                    record.setType("DIFFERENT");
                    record.setLeftData(leftRow);
                    record.setRightData(rightRow);
                    record.setDiffFields(findDiffFields(leftRow, rightRow, compareFields, ignoreFields));
                }
                records.add(record);
            }
        }
        
        return records;
    }

    /**
     * 比较两行数据
     */
    private boolean compareRows(
            Map<String, Object> leftRow,
            Map<String, Object> rightRow,
            List<String> compareFields,
            List<String> ignoreFields) {
        
        Set<String> fieldsToCompare;
        
        if (compareFields != null && !compareFields.isEmpty()) {
            fieldsToCompare = new HashSet<>(compareFields);
        } else {
            fieldsToCompare = new HashSet<>();
            fieldsToCompare.addAll(leftRow.keySet());
            fieldsToCompare.addAll(rightRow.keySet());
        }
        
        // 移除忽略字段
        if (ignoreFields != null) {
            fieldsToCompare.removeAll(ignoreFields);
        }
        
        for (String field : fieldsToCompare) {
            Object leftValue = leftRow.get(field);
            Object rightValue = rightRow.get(field);
            
            if (!Objects.equals(leftValue, rightValue)) {
                return false;
            }
        }
        
        return true;
    }

    /**
     * 找出差异字段
     */
    private List<String> findDiffFields(
            Map<String, Object> leftRow,
            Map<String, Object> rightRow,
            List<String> compareFields,
            List<String> ignoreFields) {
        
        List<String> diffFields = new ArrayList<>();
        
        Set<String> fieldsToCompare;
        
        if (compareFields != null && !compareFields.isEmpty()) {
            fieldsToCompare = new HashSet<>(compareFields);
        } else {
            fieldsToCompare = new HashSet<>();
            fieldsToCompare.addAll(leftRow.keySet());
            fieldsToCompare.addAll(rightRow.keySet());
        }
        
        if (ignoreFields != null) {
            fieldsToCompare.removeAll(ignoreFields);
        }
        
        for (String field : fieldsToCompare) {
            Object leftValue = leftRow.get(field);
            Object rightValue = rightRow.get(field);
            
            if (!Objects.equals(leftValue, rightValue)) {
                diffFields.add(field);
            }
        }
        
        return diffFields;
    }

    /**
     * 解析字段列表
     */
    private List<String> parseFields(String fieldsStr) {
        List<String> fields = new ArrayList<>();
        if (StrUtil.isBlank(fieldsStr)) {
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
     * 生成报告编号
     */
    private String generateReportNo() {
        return "DIFF" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", new Random().nextInt(10000));
    }

    /**
     * 导出到Excel
     */
    private String exportToExcel(DiffReport report, String fileName) throws IOException {
        File dir = new File(exportPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String filePath = exportPath + File.separator + fileName;
        
        try (Workbook workbook = new XSSFWorkbook()) {
            // 汇总表
            Sheet summarySheet = workbook.createSheet("汇总");
            createSummarySheet(summarySheet, report, workbook);
            
            // 源有目标无
            Sheet sourceOnlySheet = workbook.createSheet("源有目标无");
            
            // 目标有源无
            Sheet targetOnlySheet = workbook.createSheet("目标有源无");
            
            // 数据不一致
            Sheet diffSheet = workbook.createSheet("数据不一致");
            
            // 写入文件
            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }
        }
        
        return filePath;
    }

    /**
     * 创建汇总表
     */
    private void createSummarySheet(Sheet sheet, DiffReport report, Workbook workbook) {
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        int rowNum = 0;
        
        // 标题行
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("数据差异对比报告");
        titleCell.setCellStyle(headerStyle);
        
        rowNum++; // 空行
        
        // 基本信息
        addInfoRow(sheet, rowNum++, "报告编号", report.getReportNo());
        addInfoRow(sheet, rowNum++, "任务名称", report.getTaskName());
        addInfoRow(sheet, rowNum++, "左侧数据源", report.getLeftDataSourceName() + " - " + report.getLeftTableName());
        addInfoRow(sheet, rowNum++, "右侧数据源", report.getRightDataSourceName() + " - " + report.getRightTableName());
        addInfoRow(sheet, rowNum++, "主键字段", report.getPrimaryKeyField());
        addInfoRow(sheet, rowNum++, "对比时间", report.getStartTime() != null ? report.getStartTime().toString() : "");
        
        rowNum++; // 空行
        
        // 统计信息
        addInfoRow(sheet, rowNum++, "左侧数据量", report.getLeftTotalCount() != null ? report.getLeftTotalCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "右侧数据量", report.getRightTotalCount() != null ? report.getRightTotalCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "源有目标无", report.getSourceOnlyCount() != null ? report.getSourceOnlyCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "目标有源无", report.getTargetOnlyCount() != null ? report.getTargetOnlyCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "数据不一致", report.getDiffCount() != null ? report.getDiffCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "完全一致", report.getSameCount() != null ? report.getSameCount().toString() : "0");
        addInfoRow(sheet, rowNum++, "总差异数", report.getTotalDiffCount() != null ? report.getTotalDiffCount().toString() : "0");
        
        // 自动调整列宽
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void addInfoRow(Sheet sheet, int rowNum, String key, String value) {
        Row row = sheet.createRow(rowNum);
        row.createCell(0).setCellValue(key);
        row.createCell(1).setCellValue(value != null ? value : "");
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);
        return style;
    }

    /**
     * 导出到CSV
     */
    private String exportToCsv(DiffReport report, String fileName) throws IOException {
        File dir = new File(exportPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String filePath = exportPath + File.separator + fileName;
        
        try (FileWriter writer = new FileWriter(filePath)) {
            // 写入汇总信息
            writer.append("报告编号,").append(report.getReportNo()).append("\n");
            writer.append("任务名称,").append(report.getTaskName()).append("\n");
            writer.append("左侧数据源,").append(report.getLeftDataSourceName()).append(" - ").append(report.getLeftTableName()).append("\n");
            writer.append("右侧数据源,").append(report.getRightDataSourceName()).append(" - ").append(report.getRightTableName()).append("\n");
            writer.append("主键字段,").append(report.getPrimaryKeyField()).append("\n");
            writer.append("\n");
            writer.append("左侧数据量,").append(report.getLeftTotalCount() != null ? report.getLeftTotalCount().toString() : "0").append("\n");
            writer.append("右侧数据量,").append(report.getRightTotalCount() != null ? report.getRightTotalCount().toString() : "0").append("\n");
            writer.append("源有目标无,").append(report.getSourceOnlyCount() != null ? report.getSourceOnlyCount().toString() : "0").append("\n");
            writer.append("目标有源无,").append(report.getTargetOnlyCount() != null ? report.getTargetOnlyCount().toString() : "0").append("\n");
            writer.append("数据不一致,").append(report.getDiffCount() != null ? report.getDiffCount().toString() : "0").append("\n");
            writer.append("完全一致,").append(report.getSameCount() != null ? report.getSameCount().toString() : "0").append("\n");
            writer.append("总差异数,").append(report.getTotalDiffCount() != null ? report.getTotalDiffCount().toString() : "0").append("\n");
        }
        
        return filePath;
    }

    /**
     * 导出到JSON
     */
    private String exportToJson(DiffReport report, String fileName) throws IOException {
        File dir = new File(exportPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String filePath = exportPath + File.separator + fileName;
        
        try (FileWriter writer = new FileWriter(filePath)) {
            JSONObject json = new JSONObject();
            json.put("reportNo", report.getReportNo());
            json.put("taskName", report.getTaskName());
            json.put("leftDataSource", report.getLeftDataSourceName());
            json.put("leftTableName", report.getLeftTableName());
            json.put("rightDataSource", report.getRightDataSourceName());
            json.put("rightTableName", report.getRightTableName());
            json.put("primaryKeyField", report.getPrimaryKeyField());
            
            JSONObject stats = new JSONObject();
            stats.put("leftTotalCount", report.getLeftTotalCount());
            stats.put("rightTotalCount", report.getRightTotalCount());
            stats.put("sourceOnlyCount", report.getSourceOnlyCount());
            stats.put("targetOnlyCount", report.getTargetOnlyCount());
            stats.put("diffCount", report.getDiffCount());
            stats.put("sameCount", report.getSameCount());
            stats.put("totalDiffCount", report.getTotalDiffCount());
            
            json.put("statistics", stats);
            
            writer.write(JSON.toJSONString(json, true));
        }
        
        return filePath;
    }

    /**
     * 差异对比请求
     */
    @lombok.Data
    public static class DiffCompareRequest {
        private String taskName;
        private Long leftDataSourceId;
        private String leftTableName;
        private Long rightDataSourceId;
        private String rightTableName;
        private String primaryKeyField;
        private String compareFields;
        private String ignoreFields;
        private String filterCondition;
    }

    /**
     * 差异记录
     */
    @lombok.Data
    public static class DiffRecord {
        private Object key;
        private String type; // SOURCE_ONLY, TARGET_ONLY, DIFFERENT, SAME
        private Map<String, Object> leftData;
        private Map<String, Object> rightData;
        private List<String> diffFields;
    }
}
