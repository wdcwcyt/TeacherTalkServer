package com.zl.teacherttalk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CancelAccountRequest(
        @NotBlank(message = "不能为空")
        @Pattern(regexp = "^\\d{6}$", message = "必须是 6 位数字")
        String code
) {

    public CancelAccountRequest {
        code = code == null ? null : code.strip();
    }
}
