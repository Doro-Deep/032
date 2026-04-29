package com.dataplatform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 调度类型枚举
 * 定义任务调度的触发方式
 * 
 * @author DataPlatform Team
 */
@Getter
@AllArgsConstructor
public enum ScheduleTypeEnum {

    MANUAL(0, "手动触发"),
    CRON(1, "CRON表达式"),
    FIXED_RATE(2, "固定频率"),
    FIXED_DELAY(3, "固定延迟");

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
    public static ScheduleTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (ScheduleTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
