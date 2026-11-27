package com.zl.teacherttalk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zl.teacherttalk.dto.PostCommentResponse;
import com.zl.teacherttalk.entity.PostComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PostCommentMapper extends BaseMapper<PostComment> {

    @Select("""
            SELECT COUNT(*)
            FROM post_comment
            WHERE post_id = #{postId}
            """)
    long countByPostId(@Param("postId") Long postId);

    @Select("""
            SELECT pc.id,
                   pc.post_id,
                   pc.user_id AS author_id,
                   u.nickname AS author_nickname,
                   u.avatar_url AS author_avatar_url,
                   pc.content,
                   pc.created_at
            FROM post_comment pc
                     INNER JOIN `user` u ON u.id = pc.user_id
            WHERE pc.post_id = #{postId}
            ORDER BY pc.created_at ASC, pc.id ASC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<PostCommentResponse> selectCommentPage(
            @Param("postId") Long postId,
            @Param("offset") long offset,
            @Param("limit") int limit
    );

    @Select("""
            SELECT pc.id,
                   pc.post_id,
                   pc.user_id AS author_id,
                   u.nickname AS author_nickname,
                   u.avatar_url AS author_avatar_url,
                   pc.content,
                   pc.created_at
            FROM post_comment pc
                     INNER JOIN `user` u ON u.id = pc.user_id
            WHERE pc.id = #{commentId}
            """)
    PostCommentResponse selectCommentById(@Param("commentId") Long commentId);
}
