package com.dataplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dataplatform.entity.DiffReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 数据差异对比报告Mapper接口
 * 
 * @author DataPlatform Team
 */
@Mapper
public interface DiffReportMapper extends BaseMapper<DiffReport> {

    /**
     * 根据报告编号查询报告
     */
    @Select("SELECT * FROM diff_report WHERE report_no = #{reportNo} AND deleted = 0")
    DiffReport selectByReportNo(@Param("reportNo") String reportNo);
}
