package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 同步任务执行日志实体类
 * 存储同步任务每次执行的详细日志信息
 * 
 * 日志记录内容：
 * - 执行开始/结束时间
 * - 执行状态
 * - 数据统计（读取、写入、失败、忽略等）
 * - 错误信息
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sync_task_log")
@ApiModel(description = "同步任务执行日志实体")
public class SyncTaskLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 日志ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "日志ID", example = "1")
    private Long id;

    /**
     * 任务ID
     */
    @ApiModelProperty(value = "任务ID", example = "1", required = true)
    private Long taskId;

    /**
     * 任务名称（冗余存储，便于查询）
     */
    @ApiModelProperty(value = "任务名称", example = "用户信息同步")
    private String taskName;

    /**
     * 执行批次号（唯一标识一次执行）
     */
    @ApiModelProperty(value = "执行批次号", example = "20240101000001")
    private String batchNo;

    /**
     * 触发类型：0-手动触发，1-定时触发，2-API触发
     */
    @ApiModelProperty(value = "触发类型：0-手动触发，1-定时触发，2-API触发", example = "1")
    private Integer triggerType;

    /**
     * 同步类型：1-全量同步，2-增量同步
     */
    @ApiModelProperty(value = "同步类型：1-全量同步，2-增量同步", example = "1")
    private Integer syncType;

    /**
     * 本次同步起始位置
     */
    @ApiModelProperty(value = "本次同步起始位置", example = "2024-01-01 00:00:00")
    private String syncStartPosition;

    /**
     * 本次同步结束位置
     */
    @ApiModelProperty(value = "本次同步结束位置", example = "2024-01-02 00:00:00")
    private String syncEndPosition;

    /**
     * 执行状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消
     */
    @ApiModelProperty(value = "执行状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消", example = "2")
    private Integer executeStatus;

    /**
     * 执行开始时间
     */
    @ApiModelProperty(value = "执行开始时间")
    private LocalDateTime startTime;

    /**
     * 执行结束时间
     */
    @ApiModelProperty(value = "执行结束时间")
    private LocalDateTime endTime;

    /**
     * 执行耗时（毫秒）
     */
    @ApiModelProperty(value = "执行耗时（毫秒）", example = "60000")
    private Long duration;

    // ==================== 数据统计 ====================

    /**
     * 读取的总记录数
     */
    @ApiModelProperty(value = "读取的总记录数", example = "10000")
    private Long totalReadCount;

    /**
     * 成功写入的记录数
     */
    @ApiModelProperty(value = "成功写入的记录数", example = "9800")
    private Long successWriteCount;

    /**
     * 失败的记录数
     */
    @ApiModelProperty(value = "失败的记录数", example = "100")
    private Long failCount;

    /**
     * 被忽略的记录数（过滤、去重等）
     */
    @ApiModelProperty(value = "被忽略的记录数", example = "100")
    private Long ignoreCount;

    /**
     * 更新的记录数
     */
    @ApiModelProperty(value = "更新的记录数", example = "500")
    private Long updateCount;

    /**
     * 新增的记录数
     */
    @ApiModelProperty(value = "新增的记录数", example = "9300")
    private Long insertCount;

    /**
     * 删除的记录数
     */
    @ApiModelProperty(value = "删除的记录数", example = "0")
    private Long deleteCount;

    // ==================== 重试信息 ====================

    /**
     * 是否是重试执行
     */
    @ApiModelProperty(value = "是否是重试执行", example = "false")
    private Boolean isRetry;

    /**
     * 原日志ID（重试时关联）
     */
    @ApiModelProperty(value = "原日志ID", example = "1")
    private Long originalLogId;

    /**
     * 重试次数
     */
    @ApiModelProperty(value = "重试次数", example = "0")
    private Integer retryCount;

    // ==================== 错误信息 ====================

    /**
     * 错误编码
     */
    @ApiModelProperty(value = "错误编码", example = "ERR_CONN_FAILED")
    private String errorCode;

    /**
     * 错误消息
     */
    @ApiModelProperty(value = "错误消息", example = "连接数据库失败")
    private String errorMessage;

    /**
     * 错误堆栈（截取存储）
     */
    @ApiModelProperty(value = "错误堆栈")
    private String errorStack;

    /**
     * 错误发生的记录位置
     */
    @ApiModelProperty(value = "错误发生的记录位置", example = "1001")
    private Long errorRowIndex;

    /**
     * 错误发生的记录内容（JSON格式）
     */
    @ApiModelProperty(value = "错误发生的记录内容（JSON格式）")
    private String errorRowData;

    // ==================== 其他信息 ====================

    /**
     * 执行机器IP
     */
    @ApiModelProperty(value = "执行机器IP", example = "192.168.1.100")
    private String executeHost;

    /**
     * 执行用户ID
     */
    @ApiModelProperty(value = "执行用户ID", example = "1")
    private Long executeUserId;

    /**
     * 扩展信息（JSON格式存储）
     */
    @ApiModelProperty(value = "扩展信息（JSON格式）")
    private String extraInfo;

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
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;
}
