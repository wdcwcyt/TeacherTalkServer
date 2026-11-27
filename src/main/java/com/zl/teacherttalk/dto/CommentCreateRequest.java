package com.zl.teacherttalk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentCreateRequest(
        @NotBlank(message = "不能为空")
        @Size(max = 500, message = "不能超过 500 个字符")
        String content
) {

    public CommentCreateRequest {
        content = content == null ? null : content.strip();
    }
}
