package com.zl.teacherttalk.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DemandResponse(
        Long id,
        Long publisherId,
        String publisherNickname,
        String publisherAvatarUrl,
        String title,
        String subject,
        String grade,
        BigDecimal budget,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String teachingMode,
        String location,
        String status,
        Long acceptedBy,
        String acceptedByNickname,
        String acceptedByAvatarUrl,
        List<DemandScheduleResponse> weeklySchedule,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public DemandResponse {
        weeklySchedule = List.copyOf(weeklySchedule);
    }
}
