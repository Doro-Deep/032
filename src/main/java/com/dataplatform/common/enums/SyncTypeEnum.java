package com.dataplatform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 同步类型枚举
 * 定义数据同步的两种模式：全量同步和增量同步
 * 
 * @author DataPlatform Team
 */
@Getter
@AllArgsConstructor
public enum SyncTypeEnum {

    FULL_SYNC(1, "全量同步"),
    INCREMENTAL_SYNC(2, "增量同步");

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
    public static SyncTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (SyncTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
