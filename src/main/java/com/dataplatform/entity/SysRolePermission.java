package com.dataplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 角色权限关联实体类
 * 存储角色与权限的多对多关联关系
 * 
 * @author DataPlatform Team
 */
@Data
@TableName("sys_role_permission")
@ApiModel(description = "角色权限关联实体")
public class SysRolePermission implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    /**
     * 角色ID
     */
    @ApiModelProperty(value = "角色ID", example = "1", required = true)
    private Long roleId;

    /**
     * 权限ID
     */
    @ApiModelProperty(value = "权限ID", example = "1", required = true)
    private Long permissionId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 创建人ID
     */
    @ApiModelProperty(value = "创建人ID", example = "1")
    private Long createBy;
}
