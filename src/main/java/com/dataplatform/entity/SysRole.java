package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统角色实体类
 * 存储系统角色的基本信息
 * 
 * 角色分级说明：
 * - 超级管理员(ROLE_SUPER_ADMIN)：拥有系统所有权限
 * - 管理员(ROLE_ADMIN)：拥有大部分管理权限，除了用户管理
 * - 普通用户(ROLE_USER)：只能查看和执行分配的任务
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sys_role")
@ApiModel(description = "系统角色实体")
public class SysRole implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 角色ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "角色ID", example = "1")
    private Long id;

    /**
     * 角色名称
     */
    @ApiModelProperty(value = "角色名称", example = "超级管理员", required = true)
    private String roleName;

    /**
     * 角色编码（用于权限判断）
     */
    @ApiModelProperty(value = "角色编码", example = "ROLE_SUPER_ADMIN", required = true)
    private String roleCode;

    /**
     * 角色排序
     */
    @ApiModelProperty(value = "角色排序", example = "1")
    private Integer sortOrder;

    /**
     * 角色状态：0-禁用，1-启用
     */
    @ApiModelProperty(value = "角色状态：0-禁用，1-启用", example = "1")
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
     * 备注
     */
    @ApiModelProperty(value = "备注", example = "系统最高权限角色")
    private String remark;
}
