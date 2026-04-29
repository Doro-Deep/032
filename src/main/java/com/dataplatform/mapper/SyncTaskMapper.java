package com.dataplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dataplatform.entity.SyncTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 同步任务Mapper接口
 * 
 * @author DataPlatform Team
 */
@Mapper
public interface SyncTaskMapper extends BaseMapper<SyncTask> {

    /**
     * 查询需要定时执行的任务
     */
    @Select("SELECT * FROM sync_task WHERE status = 1 AND deleted = 0 AND schedule_type != 0")
    List<SyncTask> selectScheduledTasks();

    /**
     * 根据任务编码查询任务
     */
    @Select("SELECT * FROM sync_task WHERE task_code = #{taskCode} AND deleted = 0")
    SyncTask selectByTaskCode(@Param("taskCode") String taskCode);
}
