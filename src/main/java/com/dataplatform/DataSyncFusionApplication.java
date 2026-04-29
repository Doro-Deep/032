package com.dataplatform;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 多源数据同步与融合平台主启动类
 * 
 * 功能特性：
 * 1. 支持MySQL、Excel、CSV、JSON多数据源接入
 * 2. 支持自定义同步规则
 * 3. 支持增量/全量同步
 * 4. 支持数据清洗去重
 * 5. 支持同步任务调度
 * 6. 支持失败重试机制
 * 7. 支持同步日志监控
 * 8. 支持数据差异对比与导出
 * 9. 完善的权限分级控制
 * 
 * @author DataPlatform Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.dataplatform.mapper")
public class DataSyncFusionApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataSyncFusionApplication.class, args);
        System.out.println("==============================================");
        System.out.println("    多源数据同步与融合平台启动成功!");
        System.out.println("    访问地址: http://localhost:8080");
        System.out.println("    API文档:  http://localhost:8080/doc.html");
        System.out.println("==============================================");
    }
}
