package com.dataplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dataplatform.entity.DataSourceConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源配置Mapper接口
 * 
 * @author DataPlatform Team
 */
@Mapper
public interface DataSourceConfigMapper extends BaseMapper<DataSourceConfig> {

}
