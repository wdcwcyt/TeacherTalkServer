package com.zl.teacherttalk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zl.teacherttalk.dto.DemandViewRow;
import com.zl.teacherttalk.entity.Demand;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface DemandMapper extends BaseMapper<Demand> {

    long countPublicDemands(
            @Param("subject") String subject,
            @Param("status") String status,
            @Param("dayOfWeek") String dayOfWeek,
            @Param("today") LocalDate today
    );

    List<DemandViewRow> selectPublicDemandPage(
            @Param("subject") String subject,
            @Param("status") String status,
            @Param("dayOfWeek") String dayOfWeek,
            @Param("today") LocalDate today,
            @Param("offset") long offset,
            @Param("limit") int limit
    );

    DemandViewRow selectDemandView(@Param("demandId") Long demandId);

    long countMyPublishedDemands(@Param("userId") Long userId);

    long countMyAcceptedDemands(@Param("userId") Long userId);

    List<DemandViewRow> selectMyPublishedDemandPage(
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("limit") int limit
    );

    List<DemandViewRow> selectMyAcceptedDemandPage(
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("limit") int limit
    );

    int acceptDemand(
            @Param("demandId") Long demandId,
            @Param("acceptedBy") Long acceptedBy,
            @Param("updatedAt") LocalDateTime updatedAt,
            @Param("today") LocalDate today
    );

    int cancelPendingDemand(
            @Param("demandId") Long demandId,
            @Param("publisherId") Long publisherId,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    int cancelAcceptedDemand(
            @Param("demandId") Long demandId,
            @Param("userId") Long userId,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    int completeDemand(
            @Param("demandId") Long demandId,
            @Param("publisherId") Long publisherId,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}
