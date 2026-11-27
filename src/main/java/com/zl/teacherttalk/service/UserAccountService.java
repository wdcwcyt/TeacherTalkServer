package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.entity.User;
import com.zl.teacherttalk.mapper.UserMapper;
import com.zl.teacherttalk.security.CurrentUserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserAccountService {

    private static final Logger log = LoggerFactory.getLogger(UserAccountService.class);
    private static final String CANCELLED_NICKNAME = "已注销用户";

    private final UserMapper userMapper;
    private final AliyunSmsService smsService;
    private final FileStorageService fileStorageService;

    public UserAccountService(
            UserMapper userMapper,
            AliyunSmsService smsService,
            FileStorageService fileStorageService
    ) {
        this.userMapper = userMapper;
        this.smsService = smsService;
        this.fileStorageService = fileStorageService;
    }

    /**
     * 校验当前绑定手机号后注销账号，并保留历史论坛内容。
     *
     * @param code 当前账号手机号收到的 6 位验证码
     */
    public void cancelAccount(String code) {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus()) || user.getPhone() == null) {
            log.warn("注销账号时用户状态无效: userId={}", userId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        if (!smsService.verifyCode(user.getPhone(), code)) {
            log.warn("账号注销验证码核验失败: userId={}", userId);
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码错误或已过期");
        }

        LocalDateTime now = LocalDateTime.now();
        int affectedRows = userMapper.cancelAccount(
                userId,
                CANCELLED_NICKNAME,
                now,
                now
        );
        if (affectedRows != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "账号已注销或状态已发生变化");
        }

        fileStorageService.deleteManagedImagePair(user.getAvatarUrl());
        log.info("用户账号注销成功: userId={}", userId);
    }
}
