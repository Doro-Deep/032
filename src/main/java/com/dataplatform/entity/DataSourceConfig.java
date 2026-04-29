package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据源配置实体类
 * 存储所有数据源的配置信息
 * 
 * 支持的数据源类型：
 * - MySQL数据库
 * - Excel文件 (.xlsx, .xls)
 * - CSV文件 (.csv)
 * - JSON文件 (.json)
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("data_source_config")
@ApiModel(description = "数据源配置实体")
public class DataSourceConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 数据源ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "数据源ID", example = "1")
    private Long id;

    /**
     * 数据源名称
     */
    @ApiModelProperty(value = "数据源名称", example = "生产环境MySQL", required = true)
    private String sourceName;

    /**
     * 数据源类型：1-MySQL，2-Excel，3-CSV，4-JSON
     * @see com.dataplatform.common.enums.DataSourceTypeEnum
     */
    @ApiModelProperty(value = "数据源类型：1-MySQL，2-Excel，3-CSV，4-JSON", example = "1", required = true)
    private Integer sourceType;

    /**
     * 数据源描述
     */
    @ApiModelProperty(value = "数据源描述", example = "连接生产环境的MySQL数据库")
    private String description;

    // ==================== 数据库连接配置（仅MySQL类型使用） ====================

    /**
     * 数据库主机地址
     */
    @ApiModelProperty(value = "数据库主机地址", example = "localhost")
    private String host;

    /**
     * 数据库端口
     */
    @ApiModelProperty(value = "数据库端口", example = "3306")
    private Integer port;

    /**
     * 数据库名称
     */
    @ApiModelProperty(value = "数据库名称", example = "mydb")
    private String database;

    /**
     * 数据库用户名
     */
    @ApiModelProperty(value = "数据库用户名", example = "root")
    private String username;

    /**
     * 数据库密码（加密存储）
     */
    @ApiModelProperty(value = "数据库密码", example = "123456")
    private String password;

    /**
     * 数据库连接URL（可选，用于自定义连接）
     */
    @ApiModelProperty(value = "数据库连接URL", example = "jdbc:mysql://localhost:3306/mydb")
    private String jdbcUrl;

    /**
     * 数据库驱动类名
     */
    @ApiModelProperty(value = "数据库驱动类名", example = "com.mysql.cj.jdbc.Driver")
    private String driverClass;

    // ==================== 文件数据源配置（Excel/CSV/JSON使用） ====================

    /**
     * 文件路径（本地文件系统路径或URL）
     */
    @ApiModelProperty(value = "文件路径", example = "/data/file.xlsx")
    private String filePath;

    /**
     * 文件编码
     */
    @ApiModelProperty(value = "文件编码", example = "UTF-8")
    private String fileEncoding;

    /**
     * Excel工作表名称
     */
    @ApiModelProperty(value = "Excel工作表名称", example = "Sheet1")
    private String sheetName;

    /**
     * 是否有表头行
     */
    @ApiModelProperty(value = "是否有表头行", example = "true")
    private Boolean hasHeader;

    /**
     * 表头行号（从0开始）
     */
    @ApiModelProperty(value = "表头行号", example = "0")
    private Integer headerRow;

    /**
     * 数据起始行号（从0开始）
     */
    @ApiModelProperty(value = "数据起始行号", example = "1")
    private Integer dataStartRow;

    /**
     * CSV分隔符
     */
    @ApiModelProperty(value = "CSV分隔符", example = ",")
    private String delimiter;

    // ==================== 通用配置 ====================

    /**
     * 最大连接数
     */
    @ApiModelProperty(value = "最大连接数", example = "10")
    private Integer maxConnections;

    /**
     * 连接超时时间（秒）
     */
    @ApiModelProperty(value = "连接超时时间（秒）", example = "30")
    private Integer connectionTimeout;

    /**
     * 读取超时时间（秒）
     */
    @ApiModelProperty(value = "读取超时时间（秒）", example = "60")
    private Integer readTimeout;

    /**
     * 额外配置（JSON格式存储）
     */
    @ApiModelProperty(value = "额外配置（JSON格式）", example = "{\"useSSL\":false}")
    private String extraConfig;

    /**
     * 最后测试时间
     */
    @ApiModelProperty(value = "最后测试时间")
    private LocalDateTime lastTestTime;

    /**
     * 最后测试结果：0-失败，1-成功
     */
    @ApiModelProperty(value = "最后测试结果：0-失败，1-成功", example = "1")
    private Integer lastTestResult;

    /**
     * 数据源状态：0-禁用，1-启用
     */
    @ApiModelProperty(value = "数据源状态：0-禁用，1-启用", example = "1")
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
