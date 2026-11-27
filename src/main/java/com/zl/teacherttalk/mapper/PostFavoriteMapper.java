package com.zl.teacherttalk.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface PostFavoriteMapper {

    @Insert("""
            INSERT IGNORE INTO post_favorite (post_id, user_id, created_at)
            VALUES (#{postId}, #{userId}, #{createdAt})
            """)
    int insertIgnore(
            @Param("postId") Long postId,
            @Param("userId") Long userId,
            @Param("createdAt") LocalDateTime createdAt
    );

    @Delete("""
            DELETE FROM post_favorite
            WHERE post_id = #{postId}
              AND user_id = #{userId}
            """)
    int delete(
            @Param("postId") Long postId,
            @Param("userId") Long userId
    );

}
