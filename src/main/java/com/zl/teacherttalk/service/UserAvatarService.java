package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.dto.AvatarResponse;
import com.zl.teacherttalk.dto.FileUploadResponse;
import com.zl.teacherttalk.entity.User;
import com.zl.teacherttalk.mapper.UserMapper;
import com.zl.teacherttalk.security.CurrentUserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Service
public class UserAvatarService {

    private static final Logger log = LoggerFactory.getLogger(UserAvatarService.class);

    private final UserMapper userMapper;
    private final FileStorageService fileStorageService;

    public UserAvatarService(
            UserMapper userMapper,
            FileStorageService fileStorageService
    ) {
        this.userMapper = userMapper;
        this.fileStorageService = fileStorageService;
    }

    /**
     * 上传并替换当前用户头像。
     *
     * @param file 客户端上传的 JPG 或 PNG 图片
     * @return 新头像地址
     */
    public AvatarResponse updateAvatar(MultipartFile file) {
        User user = requireCurrentUser();
        String oldAvatarUrl = user.getAvatarUrl();
        FileUploadResponse uploadedImage = fileStorageService.storeImage(file);

        try {
            int affectedRows = userMapper.updateAvatarUrl(
                    user.getId(),
                    uploadedImage.url(),
                    LocalDateTime.now()
            );
            if (affectedRows != 1) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }
        } catch (RuntimeException exception) {
            fileStorageService.deleteManagedImagePair(uploadedImage.url());
            throw exception;
        }

        fileStorageService.deleteManagedImagePair(oldAvatarUrl);
        log.info("用户头像更新成功: userId={}", user.getId());
        return new AvatarResponse(uploadedImage.url());
    }

    /**
     * 清空当前用户头像。重复调用按幂等处理。
     *
     * @return 清空后的头像状态
     */
    public AvatarResponse deleteAvatar() {
        User user = requireCurrentUser();
        String oldAvatarUrl = user.getAvatarUrl();
        if (oldAvatarUrl == null || oldAvatarUrl.isBlank()) {
            return new AvatarResponse(null);
        }

        int affectedRows = userMapper.updateAvatarUrl(
                user.getId(),
                null,
                LocalDateTime.now()
        );
        if (affectedRows != 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        fileStorageService.deleteManagedImagePair(oldAvatarUrl);
        log.info("用户头像已删除: userId={}", user.getId());
        return new AvatarResponse(null);
    }

    private User requireCurrentUser() {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            log.warn("当前用户不存在: userId={}", userId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
