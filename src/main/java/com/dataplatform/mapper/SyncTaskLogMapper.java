package com.dataplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dataplatform.entity.SyncTaskLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 同步任务日志Mapper接口
 * 
 * @author DataPlatform Team
 */
@Mapper
public interface SyncTaskLogMapper extends BaseMapper<SyncTaskLog> {

    /**
     * 根据任务ID查询最近N条日志
     */
    @Select("SELECT * FROM sync_task_log WHERE task_id = #{taskId} ORDER BY create_time DESC LIMIT #{limit}")
    List<SyncTaskLog> selectRecentLogs(@Param("taskId") Long taskId, @Param("limit") Integer limit);

    /**
     * 根据批次号查询日志
     */
    @Select("SELECT * FROM sync_task_log WHERE batch_no = #{batchNo}")
    SyncTaskLog selectByBatchNo(@Param("batchNo") String batchNo);

    /**
     * 查询执行中的任务日志
     */
    @Select("SELECT * FROM sync_task_log WHERE execute_status = 1 ORDER BY create_time DESC")
    List<SyncTaskLog> selectRunningLogs();
}
