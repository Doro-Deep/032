package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统权限实体类
 * 存储系统权限的基本信息
 * 
 * 权限类型说明：
 * - 菜单权限：用于控制菜单显示
 * - 按钮权限：用于控制按钮操作
 * - API权限：用于控制接口访问
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sys_permission")
@ApiModel(description = "系统权限实体")
public class SysPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 权限ID（主键）
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "权限ID", example = "1")
    private Long id;

    /**
     * 父级权限ID
     */
    @ApiModelProperty(value = "父级权限ID", example = "0")
    private Long parentId;

    /**
     * 权限名称
     */
    @ApiModelProperty(value = "权限名称", example = "用户管理", required = true)
    private String permissionName;

    /**
     * 权限编码（用于权限判断）
     */
    @ApiModelProperty(value = "权限编码", example = "system:user:list", required = true)
    private String permissionCode;

    /**
     * 权限类型：1-菜单，2-按钮，3-API
     */
    @ApiModelProperty(value = "权限类型：1-菜单，2-按钮，3-API", example = "1")
    private Integer permissionType;

    /**
     * 路由/API路径
     */
    @ApiModelProperty(value = "路由/API路径", example = "/system/user")
    private String path;

    /**
     * 请求方法（GET/POST/PUT/DELETE）
     */
    @ApiModelProperty(value = "请求方法", example = "GET")
    private String method;

    /**
     * 权限排序
     */
    @ApiModelProperty(value = "权限排序", example = "1")
    private Integer sortOrder;

    /**
     * 图标
     */
    @ApiModelProperty(value = "图标", example = "user")
    private String icon;

    /**
     * 权限状态：0-禁用，1-启用
     */
    @ApiModelProperty(value = "权限状态：0-禁用，1-启用", example = "1")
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
    @ApiModelProperty(value = "备注")
    private String remark;
}
