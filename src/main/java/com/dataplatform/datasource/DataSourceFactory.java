package com.dataplatform.datasource;

import com.dataplatform.common.enums.DataSourceTypeEnum;
import com.dataplatform.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据源工厂
 * 管理所有数据源类型的实例
 * 
 * @author DataPlatform Team
 */
@Component
public class DataSourceFactory {

    /**
     * 数据源实例缓存
     */
    private final Map<String, IDataSource> dataSourceMap = new ConcurrentHashMap<>();

    /**
     * 构造函数，自动注入所有数据源实现
     */
    @Autowired
    public DataSourceFactory(Map<String, IDataSource> dataSources) {
        dataSources.values().forEach(ds -> {
            dataSourceMap.put(ds.getType().toUpperCase(), ds);
        });
    }

    /**
     * 根据数据源类型获取数据源实例
     * @param type 数据源类型编码
     * @return 数据源实例
     */
    public IDataSource getDataSource(Integer type) {
        DataSourceTypeEnum typeEnum = DataSourceTypeEnum.getByCode(type);
        if (typeEnum == null) {
            throw new BusinessException("不支持的数据源类型: " + type);
        }
        return getDataSource(typeEnum.name());
    }

    /**
     * 根据数据源类型名称获取数据源实例
     * @param typeName 数据源类型名称
     * @return 数据源实例
     */
    public IDataSource getDataSource(String typeName) {
        if (typeName == null) {
            throw new BusinessException("数据源类型不能为空");
        }
        IDataSource dataSource = dataSourceMap.get(typeName.toUpperCase());
        if (dataSource == null) {
            throw new BusinessException("不支持的数据源类型: " + typeName);
        }
        return dataSource;
    }

    /**
     * 检查是否支持指定的数据源类型
     * @param type 数据源类型
     * @return 是否支持
     */
    public boolean supports(Integer type) {
        DataSourceTypeEnum typeEnum = DataSourceTypeEnum.getByCode(type);
        if (typeEnum == null) {
            return false;
        }
        return dataSourceMap.containsKey(typeEnum.name().toUpperCase());
    }
}
