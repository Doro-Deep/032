package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据清洗规则实体类
 * 存储数据清洗的规则配置
 * 
 * 清洗规则类型：
 * - 字段过滤：过滤掉不需要的字段
 * - 数据转换：数据类型转换、格式转换等
 * - 数据过滤：根据条件过滤记录
 * - 数据填充：填充空值或默认值
 * - 数据标准化：统一格式（如日期、金额等）
 * - 自定义脚本：执行自定义清洗逻辑
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("clean_rule")
@ApiModel(description = "数据清洗规则实体")
public class CleanRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 规则ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "规则ID", example = "1")
    private Long id;

    /**
     * 规则名称
     */
    @ApiModelProperty(value = "规则名称", example = "日期格式标准化", required = true)
    private String ruleName;

    /**
     * 规则编码
     */
    @ApiModelProperty(value = "规则编码", example = "date_normalize", required = true)
    private String ruleCode;

    /**
     * 规则描述
     */
    @ApiModelProperty(value = "规则描述", example = "将日期字段统一格式化为yyyy-MM-dd")
    private String description;

    /**
     * 规则类型：
     * 1-字段过滤（过滤字段）
     * 2-数据转换（类型转换、格式转换）
     * 3-数据过滤（过滤记录）
     * 4-数据填充（填充空值）
     * 5-数据标准化（统一格式）
     * 6-自定义脚本（执行脚本）
     */
    @ApiModelProperty(value = "规则类型", example = "5", required = true)
    private Integer ruleType;

    /**
     * 目标字段名（多个用逗号分隔）
     */
    @ApiModelProperty(value = "目标字段名（多个用逗号分隔）", example = "create_time,update_time")
    private String targetFields;

    /**
     * 源字段名（用于字段映射场景）
     */
    @ApiModelProperty(value = "源字段名", example = "original_date")
    private String sourceField;

    // ==================== 规则配置 ====================

    /**
     * 过滤条件（JSON格式）
     * 示例：{"operator":"gt","field":"age","value":18}
     */
    @ApiModelProperty(value = "过滤条件（JSON格式）", example = "{\"operator\":\"gt\",\"field\":\"age\",\"value\":18}")
    private String filterCondition;

    /**
     * 转换规则（JSON格式）
     * 示例：{"fromFormat":"yyyy/MM/dd","toFormat":"yyyy-MM-dd"}
     */
    @ApiModelProperty(value = "转换规则（JSON格式）", example = "{\"fromFormat\":\"yyyy/MM/dd\",\"toFormat\":\"yyyy-MM-dd\"}")
    private String transformRule;

    /**
     * 默认值（用于填充空值）
     */
    @ApiModelProperty(value = "默认值", example = "0")
    private String defaultValue;

    /**
     * 默认值类型：1-字符串，2-数字，3-布尔，4-日期，5-空值
     */
    @ApiModelProperty(value = "默认值类型", example = "2")
    private Integer defaultValueType;

    /**
     * 正则表达式（用于匹配或替换）
     */
    @ApiModelProperty(value = "正则表达式", example = "^\\d{11}$")
    private String regexPattern;

    /**
     * 替换值（用于正则替换）
     */
    @ApiModelProperty(value = "替换值", example = "***")
    private String replacement;

    /**
     * 自定义脚本（Groovy/JavaScript等）
     */
    @ApiModelProperty(value = "自定义脚本", example = "return value.trim()")
    private String customScript;

    /**
     * 脚本语言：1-Groovy，2-JavaScript
     */
    @ApiModelProperty(value = "脚本语言：1-Groovy，2-JavaScript", example = "1")
    private Integer scriptLanguage;

    // ==================== 执行配置 ====================

    /**
     * 执行顺序（越小越先执行）
     */
    @ApiModelProperty(value = "执行顺序", example = "1")
    private Integer executeOrder;

    /**
     * 是否启用
     */
    @ApiModelProperty(value = "是否启用", example = "true")
    private Boolean enabled;

    /**
     * 错误处理策略：1-忽略继续，2-终止执行，3-使用默认值
     */
    @ApiModelProperty(value = "错误处理策略：1-忽略继续，2-终止执行，3-使用默认值", example = "1")
    private Integer errorStrategy;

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
