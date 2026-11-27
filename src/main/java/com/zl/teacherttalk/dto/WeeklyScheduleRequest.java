package com.zl.teacherttalk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.Locale;

public record WeeklyScheduleRequest(
        @NotBlank(message = "不能为空")
        String dayOfWeek,

        @NotNull(message = "不能为空")
        @JsonFormat(pattern = "HH:mm")
        LocalTime startTime,

        @NotNull(message = "不能为空")
        @JsonFormat(pattern = "HH:mm")
        LocalTime endTime
) {

    public WeeklyScheduleRequest {
        dayOfWeek = dayOfWeek == null
                ? null
                : dayOfWeek.strip().toUpperCase(Locale.ROOT);
    }
}
