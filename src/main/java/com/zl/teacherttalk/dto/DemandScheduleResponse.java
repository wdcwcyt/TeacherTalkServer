package com.zl.teacherttalk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;

public record DemandScheduleResponse(
        String dayOfWeek,

        @JsonFormat(pattern = "HH:mm")
        LocalTime startTime,

        @JsonFormat(pattern = "HH:mm")
        LocalTime endTime
) {
}
