package com.dataplatform.datasource;

import com.dataplatform.entity.DataSourceConfig;

import java.util.List;
import java.util.Map;

/**
 * 数据源接口
 * 定义所有数据源必须实现的核心方法
 * 
 * @author DataPlatform Team
 */
public interface IDataSource {

    /**
     * 获取数据源类型
     * @return 数据源类型
     */
    String getType();

    /**
     * 测试连接
     * @param config 数据源配置
     * @return 连接是否成功
     */
    boolean testConnection(DataSourceConfig config);

    /**
     * 获取表名列表
     * @param config 数据源配置
     * @return 表名列表
     */
    List<String> getTableNames(DataSourceConfig config);

    /**
     * 获取表的字段信息
     * @param config 数据源配置
     * @param tableName 表名
     * @return 字段列表（字段名->字段类型）
     */
    Map<String, String> getTableFields(DataSourceConfig config, String tableName);

    /**
     * 读取数据（全量）
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param fields 要读取的字段列表
     * @return 数据列表
     */
    List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields);

    /**
     * 读取数据（带过滤条件）
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param fields 要读取的字段列表
     * @param filter 过滤条件（SQL条件或自定义过滤）
     * @return 数据列表
     */
    List<Map<String, Object>> readData(DataSourceConfig config, String tableName, List<String> fields, String filter);

    /**
     * 写入数据
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param data 数据列表
     * @return 成功写入的数量
     */
    long writeData(DataSourceConfig config, String tableName, List<Map<String, Object>> data);

    /**
     * 更新数据
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param data 数据列表
     * @param keyField 主键字段
     * @return 成功更新的数量
     */
    long updateData(DataSourceConfig config, String tableName, List<Map<String, Object>> data, String keyField);

    /**
     * 删除数据
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param keyValues 主键值列表
     * @param keyField 主键字段
     * @return 成功删除的数量
     */
    long deleteData(DataSourceConfig config, String tableName, List<Object> keyValues, String keyField);

    /**
     * 获取记录总数
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @return 记录总数
     */
    long getCount(DataSourceConfig config, String tableName);

    /**
     * 获取记录总数（带过滤条件）
     * @param config 数据源配置
     * @param tableName 表名/文件名
     * @param filter 过滤条件
     * @return 记录总数
     */
    long getCount(DataSourceConfig config, String tableName, String filter);

    /**
     * 关闭连接/释放资源
     */
    void close();
}
