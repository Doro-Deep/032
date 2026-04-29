package com.dataplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dataplatform.entity.CleanRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 数据清洗规则Mapper接口
 * 
 * @author DataPlatform Team
 */
@Mapper
public interface CleanRuleMapper extends BaseMapper<CleanRule> {

    /**
     * 根据规则ID列表查询启用的规则，并按执行顺序排序
     */
    @Select("<script>" +
            "SELECT * FROM clean_rule WHERE id IN " +
            "<foreach item='id' collection='ids' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            " AND enabled = 1 AND deleted = 0 ORDER BY execute_order ASC" +
            "</script>")
    List<CleanRule> selectEnabledByIds(@Param("ids") List<Long> ids);

    /**
     * 查询所有启用的规则
     */
    @Select("SELECT * FROM clean_rule WHERE enabled = 1 AND deleted = 0 ORDER BY execute_order ASC")
    List<CleanRule> selectAllEnabled();
}
