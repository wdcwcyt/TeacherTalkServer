package com.zl.teacherttalk.controller;

import com.zl.teacherttalk.common.Result;
import com.zl.teacherttalk.dto.CancelAccountRequest;
import com.zl.teacherttalk.dto.UpdateUserRequest;
import com.zl.teacherttalk.dto.UserResponse;
import com.zl.teacherttalk.service.UserAccountService;
import com.zl.teacherttalk.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserAccountService userAccountService;
    private final UserProfileService userProfileService;

    public UserController(
            UserAccountService userAccountService,
            UserProfileService userProfileService
    ) {
        this.userAccountService = userAccountService;
        this.userProfileService = userProfileService;
    }

    @PutMapping
    public Result<UserResponse> update(@Valid @RequestBody UpdateUserRequest request) {
        return Result.success(userProfileService.updateNickname(request));
    }

    @PostMapping("/cancel")
    public Result<Void> cancel(@Valid @RequestBody CancelAccountRequest request) {
        userAccountService.cancelAccount(request.code());
        return Result.success();
    }
}
