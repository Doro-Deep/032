package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据差异对比报告实体类
 * 存储数据源之间数据差异对比的结果
 * 
 * 差异类型：
 * - 源有目标无：数据只在源数据源存在
 * - 目标有源无：数据只在目标数据源存在
 * - 数据不一致：两边都存在但数据不同
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("diff_report")
@ApiModel(description = "数据差异对比报告实体")
public class DiffReport implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 报告ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "报告ID", example = "1")
    private Long id;

    /**
     * 报告编号
     */
    @ApiModelProperty(value = "报告编号", example = "DIFF202401010001")
    private String reportNo;

    /**
     * 对比任务名称
     */
    @ApiModelProperty(value = "对比任务名称", example = "用户数据对比")
    private String taskName;

    /**
     * 左侧数据源ID
     */
    @ApiModelProperty(value = "左侧数据源ID", example = "1")
    private Long leftDataSourceId;

    /**
     * 左侧数据源名称
     */
    @ApiModelProperty(value = "左侧数据源名称", example = "源库MySQL")
    private String leftDataSourceName;

    /**
     * 左侧表名
     */
    @ApiModelProperty(value = "左侧表名", example = "user_info")
    private String leftTableName;

    /**
     * 右侧数据源ID
     */
    @ApiModelProperty(value = "右侧数据源ID", example = "2")
    private Long rightDataSourceId;

    /**
     * 右侧数据源名称
     */
    @ApiModelProperty(value = "右侧数据源名称", example = "目标库MySQL")
    private String rightDataSourceName;

    /**
     * 右侧表名
     */
    @ApiModelProperty(value = "右侧表名", example = "target_user_info")
    private String rightTableName;

    /**
     * 主键字段（用于匹配记录）
     */
    @ApiModelProperty(value = "主键字段", example = "id")
    private String primaryKeyField;

    /**
     * 对比字段（多个用逗号分隔，为空则对比所有字段）
     */
    @ApiModelProperty(value = "对比字段", example = "name,phone,email")
    private String compareFields;

    /**
     * 忽略字段（多个用逗号分隔）
     */
    @ApiModelProperty(value = "忽略字段", example = "create_time,update_time")
    private String ignoreFields;

    /**
     * 过滤条件（SQL条件表达式）
     */
    @ApiModelProperty(value = "过滤条件", example = "status = 1")
    private String filterCondition;

    // ==================== 对比结果统计 ====================

    /**
     * 左侧数据源总记录数
     */
    @ApiModelProperty(value = "左侧数据源总记录数", example = "10000")
    private Long leftTotalCount;

    /**
     * 右侧数据源总记录数
     */
    @ApiModelProperty(value = "右侧数据源总记录数", example = "9800")
    private Long rightTotalCount;

    /**
     * 源有目标无的记录数
     */
    @ApiModelProperty(value = "源有目标无的记录数", example = "300")
    private Long sourceOnlyCount;

    /**
     * 目标有源无的记录数
     */
    @ApiModelProperty(value = "目标有源无的记录数", example = "100")
    private Long targetOnlyCount;

    /**
     * 数据不一致的记录数
     */
    @ApiModelProperty(value = "数据不一致的记录数", example = "50")
    private Long diffCount;

    /**
     * 完全一致的记录数
     */
    @ApiModelProperty(value = "完全一致的记录数", example = "9650")
    private Long sameCount;

    /**
     * 差异记录总数
     */
    @ApiModelProperty(value = "差异记录总数", example = "450")
    private Long totalDiffCount;

    // ==================== 执行信息 ====================

    /**
     * 对比状态：0-进行中，1-已完成，2-失败
     */
    @ApiModelProperty(value = "对比状态：0-进行中，1-已完成，2-失败", example = "1")
    private Integer status;

    /**
     * 开始时间
     */
    @ApiModelProperty(value = "开始时间")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @ApiModelProperty(value = "结束时间")
    private LocalDateTime endTime;

    /**
     * 耗时（毫秒）
     */
    @ApiModelProperty(value = "耗时（毫秒）", example = "120000")
    private Long duration;

    /**
     * 错误消息
     */
    @ApiModelProperty(value = "错误消息")
    private String errorMessage;

    // ==================== 导出信息 ====================

    /**
     * 是否已导出
     */
    @ApiModelProperty(value = "是否已导出", example = "true")
    private Boolean exported;

    /**
     * 导出文件路径
     */
    @ApiModelProperty(value = "导出文件路径", example = "/exports/diff_report_20240101.xlsx")
    private String exportFilePath;

    /**
     * 导出文件格式：1-Excel，2-CSV，3-JSON
     */
    @ApiModelProperty(value = "导出文件格式：1-Excel，2-CSV，3-JSON", example = "1")
    private Integer exportFormat;

    /**
     * 导出时间
     */
    @ApiModelProperty(value = "导出时间")
    private LocalDateTime exportTime;

    /**
     * 逻辑删除标志：0-未删除，1-已删除
     */
    @TableLogic
    @ApiModelProperty(value = "逻辑删除标志：0-未删除，1-已删除", example = "0")
    private Integer deleted;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateTime;

    /**
     * 创建人ID
     */
    @ApiModelProperty(value = "创建人ID", example = "1")
    private Long createBy;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;
}
