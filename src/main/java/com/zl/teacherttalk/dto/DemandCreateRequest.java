package com.zl.teacherttalk.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public record DemandCreateRequest(
        @NotBlank(message = "不能为空")
        @Size(max = 100, message = "不能超过 100 个字符")
        String title,

        @NotBlank(message = "不能为空")
        String subject,

        @NotBlank(message = "不能为空")
        String grade,

        @NotNull(message = "不能为空")
        @DecimalMin(value = "0.01", message = "必须大于 0")
        @Digits(integer = 8, fraction = 2, message = "最多 8 位整数和 2 位小数")
        BigDecimal budget,

        @NotBlank(message = "不能为空")
        @Size(max = 2000, message = "不能超过 2000 个字符")
        String description,

        @NotNull(message = "不能为空")
        LocalDate startDate,

        @NotNull(message = "不能为空")
        LocalDate endDate,

        @NotBlank(message = "不能为空")
        String teachingMode,

        @Size(max = 100, message = "不能超过 100 个字符")
        String location,

        @NotNull(message = "不能为空")
        @Size(min = 1, max = 14, message = "每周必须填写 1～14 个时间段")
        List<@NotNull(message = "不能包含空时间段") @Valid WeeklyScheduleRequest> weeklySchedule
) {

    public DemandCreateRequest {
        title = normalizeText(title);
        subject = normalizeEnum(subject);
        grade = normalizeEnum(grade);
        description = normalizeText(description);
        teachingMode = normalizeEnum(teachingMode);
        location = normalizeText(location);
    }

    private static String normalizeText(String value) {
        return value == null ? null : value.strip();
    }

    private static String normalizeEnum(String value) {
        return value == null ? null : value.strip().toUpperCase(Locale.ROOT);
    }
}
