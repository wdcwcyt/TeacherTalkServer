package com.zl.teacherttalk.controller;

import com.zl.teacherttalk.common.Result;
import com.zl.teacherttalk.dto.AvatarResponse;
import com.zl.teacherttalk.service.UserAvatarService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users/me/avatar")
public class UserAvatarController {

    private final UserAvatarService userAvatarService;

    public UserAvatarController(UserAvatarService userAvatarService) {
        this.userAvatarService = userAvatarService;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<AvatarResponse> updateAvatar(
            @RequestPart("file") MultipartFile file
    ) {
        return Result.success(userAvatarService.updateAvatar(file));
    }

    @DeleteMapping
    public Result<AvatarResponse> deleteAvatar() {
        return Result.success(userAvatarService.deleteAvatar());
    }
}
