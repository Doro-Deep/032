package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 同步任务实体类
 * 存储数据同步任务的配置信息
 * 
 * 任务执行流程：
 * 1. 从源数据源读取数据
 * 2. 应用数据清洗规则
 * 3. 应用数据去重规则
 * 4. 同步到目标数据源
 * 5. 记录同步日志
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sync_task")
@ApiModel(description = "同步任务实体")
public class SyncTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "任务ID", example = "1")
    private Long id;

    /**
     * 任务名称
     */
    @ApiModelProperty(value = "任务名称", example = "用户信息同步", required = true)
    private String taskName;

    /**
     * 任务编码（唯一标识）
     */
    @ApiModelProperty(value = "任务编码", example = "sync_user_info", required = true)
    private String taskCode;

    /**
     * 任务描述
     */
    @ApiModelProperty(value = "任务描述", example = "同步用户信息从源库到目标库")
    private String description;

    // ==================== 数据源配置 ====================

    /**
     * 源数据源ID
     */
    @ApiModelProperty(value = "源数据源ID", example = "1", required = true)
    private Long sourceDataSourceId;

    /**
     * 源数据表名/文件名
     */
    @ApiModelProperty(value = "源数据表名/文件名", example = "user_info", required = true)
    private String sourceTableName;

    /**
     * 目标数据源ID
     */
    @ApiModelProperty(value = "目标数据源ID", example = "2", required = true)
    private Long targetDataSourceId;

    /**
     * 目标表名/文件名
     */
    @ApiModelProperty(value = "目标表名/文件名", example = "target_user_info", required = true)
    private String targetTableName;

    // ==================== 同步类型配置 ====================

    /**
     * 同步类型：1-全量同步，2-增量同步
     * @see com.dataplatform.common.enums.SyncTypeEnum
     */
    @ApiModelProperty(value = "同步类型：1-全量同步，2-增量同步", example = "1", required = true)
    private Integer syncType;

    /**
     * 增量字段名（用于增量同步）
     */
    @ApiModelProperty(value = "增量字段名", example = "update_time")
    private String incrementalField;

    /**
     * 增量字段类型：1-时间戳，2-自增ID，3-字符串
     */
    @ApiModelProperty(value = "增量字段类型：1-时间戳，2-自增ID，3-字符串", example = "1")
    private Integer incrementalFieldType;

    /**
     * 上次同步位置值
     */
    @ApiModelProperty(value = "上次同步位置值", example = "2024-01-01 00:00:00")
    private String lastSyncPosition;

    // ==================== 字段映射配置 ====================

    /**
     * 字段映射配置（JSON格式）
     * 示例：[{"sourceField":"id","targetField":"user_id","transform":"","required":true},...]
     */
    @ApiModelProperty(value = "字段映射配置（JSON格式）", example = "[{\"sourceField\":\"id\",\"targetField\":\"user_id\"}]")
    private String fieldMapping;

    /**
     * 是否忽略未映射的字段
     */
    @ApiModelProperty(value = "是否忽略未映射的字段", example = "true")
    private Boolean ignoreUnmappedFields;

    // ==================== 数据清洗配置 ====================

    /**
     * 是否启用数据清洗
     */
    @ApiModelProperty(value = "是否启用数据清洗", example = "true")
    private Boolean enableClean;

    /**
     * 数据清洗规则ID（多个用逗号分隔）
     */
    @ApiModelProperty(value = "数据清洗规则ID（多个用逗号分隔）", example = "1,2,3")
    private String cleanRuleIds;

    // ==================== 数据去重配置 ====================

    /**
     * 是否启用数据去重
     */
    @ApiModelProperty(value = "是否启用数据去重", example = "true")
    private Boolean enableDeduplication;

    /**
     * 去重字段（多个用逗号分隔）
     */
    @ApiModelProperty(value = "去重字段（多个用逗号分隔）", example = "user_id,phone")
    private String deduplicationFields;

    /**
     * 去重策略：1-保留第一条，2-保留最后一条，3-自定义
     */
    @ApiModelProperty(value = "去重策略：1-保留第一条，2-保留最后一条，3-自定义", example = "1")
    private Integer deduplicationStrategy;

    // ==================== 调度配置 ====================

    /**
     * 调度类型：0-手动触发，1-CRON表达式，2-固定频率，3-固定延迟
     * @see com.dataplatform.common.enums.ScheduleTypeEnum
     */
    @ApiModelProperty(value = "调度类型：0-手动触发，1-CRON表达式，2-固定频率，3-固定延迟", example = "1", required = true)
    private Integer scheduleType;

    /**
     * CRON表达式
     */
    @ApiModelProperty(value = "CRON表达式", example = "0 0 * * * ?")
    private String cronExpression;

    /**
     * 固定频率（秒）
     */
    @ApiModelProperty(value = "固定频率（秒）", example = "3600")
    private Integer fixedRate;

    /**
     * 固定延迟（秒）
     */
    @ApiModelProperty(value = "固定延迟（秒）", example = "3600")
    private Integer fixedDelay;

    // ==================== 失败重试配置 ====================

    /**
     * 是否启用失败重试
     */
    @ApiModelProperty(value = "是否启用失败重试", example = "true")
    private Boolean enableRetry;

    /**
     * 最大重试次数
     */
    @ApiModelProperty(value = "最大重试次数", example = "3")
    private Integer maxRetryCount;

    /**
     * 重试间隔（秒）
     */
    @ApiModelProperty(value = "重试间隔（秒）", example = "5")
    private Integer retryInterval;

    // ==================== 批量处理配置 ====================

    /**
     * 批量处理大小
     */
    @ApiModelProperty(value = "批量处理大小", example = "1000")
    private Integer batchSize;

    /**
     * 事务提交大小
     */
    @ApiModelProperty(value = "事务提交大小", example = "1000")
    private Integer commitSize;

    // ==================== 运行状态 ====================

    /**
     * 任务状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消
     * @see com.dataplatform.common.enums.TaskStatusEnum
     */
    @ApiModelProperty(value = "任务状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消", example = "0")
    private Integer taskStatus;

    /**
     * 上次执行时间
     */
    @ApiModelProperty(value = "上次执行时间")
    private LocalDateTime lastExecuteTime;

    /**
     * 上次执行结果：0-失败，1-成功
     */
    @ApiModelProperty(value = "上次执行结果：0-失败，1-成功", example = "1")
    private Integer lastExecuteResult;

    /**
     * 上次执行记录ID
     */
    @ApiModelProperty(value = "上次执行记录ID", example = "100")
    private Long lastExecuteLogId;

    /**
     * 下次执行时间
     */
    @ApiModelProperty(value = "下次执行时间")
    private LocalDateTime nextExecuteTime;

    // ==================== 统计信息 ====================

    /**
     * 总执行次数
     */
    @ApiModelProperty(value = "总执行次数", example = "10")
    private Integer totalExecuteCount;

    /**
     * 成功执行次数
     */
    @ApiModelProperty(value = "成功执行次数", example = "8")
    private Integer successCount;

    /**
     * 失败执行次数
     */
    @ApiModelProperty(value = "失败执行次数", example = "2")
    private Integer failCount;

    /**
     * 任务状态：0-禁用，1-启用
     */
    @ApiModelProperty(value = "任务状态：0-禁用，1-启用", example = "1")
    private Integer status;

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
     * 更新人ID
     */
    @ApiModelProperty(value = "更新人ID", example = "1")
    private Long updateBy;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;
}
