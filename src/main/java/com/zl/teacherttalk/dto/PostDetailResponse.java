package com.zl.teacherttalk.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PostDetailResponse(
        Long id,
        String title,
        String content,
        List<String> imageUrls,
        Long authorId,
        String authorNickname,
        String authorAvatarUrl,
        int likeCount,
        int favoriteCount,
        int commentCount,
        boolean liked,
        boolean favorited,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public PostDetailResponse {
        title = title == null ? "" : title;
        imageUrls = List.copyOf(imageUrls);
    }

    public static PostDetailResponse from(
            PostDetailRow row,
            List<String> imageUrls
    ) {
        return new PostDetailResponse(
                row.getId(),
                row.getTitle(),
                row.getContent(),
                imageUrls,
                row.getAuthorId(),
                row.getAuthorNickname(),
                row.getAuthorAvatarUrl(),
                row.getLikeCount(),
                row.getFavoriteCount(),
                row.getCommentCount(),
                Boolean.TRUE.equals(row.getLiked()),
                Boolean.TRUE.equals(row.getFavorited()),
                row.getCreatedAt(),
                row.getUpdatedAt()
        );
    }
}
