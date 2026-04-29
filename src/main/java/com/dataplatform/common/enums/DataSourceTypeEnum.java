package com.dataplatform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据源类型枚举
 * 定义系统支持的所有数据源类型
 * 
 * @author DataPlatform Team
 */
@Getter
@AllArgsConstructor
public enum DataSourceTypeEnum {

    MYSQL(1, "MySQL数据库"),
    EXCEL(2, "Excel文件"),
    CSV(3, "CSV文件"),
    JSON(4, "JSON文件");

    /**
     * 类型编码
     */
    private final Integer code;

    /**
     * 类型描述
     */
    private final String desc;

    /**
     * 根据编码获取枚举
     */
    public static DataSourceTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (DataSourceTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据名称获取枚举（不区分大小写）
     */
    public static DataSourceTypeEnum getByName(String name) {
        if (name == null) {
            return null;
        }
        for (DataSourceTypeEnum type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
