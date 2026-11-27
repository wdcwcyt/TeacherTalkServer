package com.zl.teacherttalk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "不能为空")
        @Size(min = 2, max = 20, message = "长度必须为 2～20 个字符")
        String nickname
) {

    public UpdateUserRequest {
        nickname = nickname == null ? null : nickname.strip();
    }
}
