package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.dto.UpdateUserRequest;
import com.zl.teacherttalk.dto.UserResponse;
import com.zl.teacherttalk.entity.User;
import com.zl.teacherttalk.mapper.UserMapper;
import com.zl.teacherttalk.security.CurrentUserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);
    private static final int NICKNAME_MIN_LENGTH = 2;
    private static final int NICKNAME_MAX_LENGTH = 20;

    private final UserMapper userMapper;

    public UserProfileService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 修改当前用户昵称，并返回修改后的公开用户信息。
     *
     * @param request 修改资料请求
     * @return 修改后的当前用户信息
     */
    public UserResponse updateNickname(UpdateUserRequest request) {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            log.warn("修改昵称时用户状态无效: userId={}", userId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String nickname = normalizeNickname(request.nickname());
        if (nickname.equals(user.getNickname())) {
            return UserResponse.from(user);
        }

        LocalDateTime now = LocalDateTime.now();
        int affectedRows = userMapper.updateNickname(userId, nickname, now);
        if (affectedRows != 1) {
            log.warn("修改昵称失败，用户状态可能已变化: userId={}", userId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        user.setNickname(nickname);
        user.setUpdatedAt(now);
        log.info("用户昵称修改成功: userId={}", userId);
        return UserResponse.from(user);
    }

    private String normalizeNickname(String nickname) {
        String normalizedNickname = nickname == null ? "" : nickname.strip();
        if (normalizedNickname.length() < NICKNAME_MIN_LENGTH
                || normalizedNickname.length() > NICKNAME_MAX_LENGTH) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "nickname 长度必须为 2～20 个字符"
            );
        }
        return normalizedNickname;
    }
}
