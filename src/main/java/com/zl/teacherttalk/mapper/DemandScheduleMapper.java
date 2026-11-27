package com.zl.teacherttalk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zl.teacherttalk.entity.DemandSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DemandScheduleMapper extends BaseMapper<DemandSchedule> {

    List<DemandSchedule> selectByDemandId(@Param("demandId") Long demandId);

    List<DemandSchedule> selectByDemandIds(@Param("demandIds") List<Long> demandIds);
}
