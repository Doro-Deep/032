package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统用户实体类
 * 存储系统用户的基本信息
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sys_user")
@ApiModel(description = "系统用户实体")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "用户ID", example = "1")
    private Long id;

    /**
     * 用户名（登录账号）
     */
    @ApiModelProperty(value = "用户名（登录账号）", example = "admin", required = true)
    private String username;

    /**
     * 密码（加密存储）
     */
    @ApiModelProperty(value = "密码（加密存储）", example = "123456", required = true)
    private String password;

    /**
     * 真实姓名
     */
    @ApiModelProperty(value = "真实姓名", example = "管理员")
    private String realName;

    /**
     * 邮箱
     */
    @ApiModelProperty(value = "邮箱", example = "admin@example.com")
    private String email;

    /**
     * 手机号
     */
    @ApiModelProperty(value = "手机号", example = "13800138000")
    private String phone;

    /**
     * 用户状态：0-禁用，1-启用
     */
    @ApiModelProperty(value = "用户状态：0-禁用，1-启用", example = "1")
    private Integer status;

    /**
     * 最后登录时间
     */
    @ApiModelProperty(value = "最后登录时间")
    private LocalDateTime lastLoginTime;

    /**
     * 最后登录IP
     */
    @ApiModelProperty(value = "最后登录IP", example = "192.168.1.1")
    private String lastLoginIp;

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
    @ApiModelProperty(value = "备注", example = "系统管理员")
    private String remark;
}
