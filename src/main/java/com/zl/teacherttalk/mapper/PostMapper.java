package com.zl.teacherttalk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zl.teacherttalk.dto.PostDetailRow;
import com.zl.teacherttalk.dto.PostListRow;
import com.zl.teacherttalk.dto.PostThumbnailRow;
import com.zl.teacherttalk.entity.Post;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PostMapper extends BaseMapper<Post> {

    @Select("SELECT EXISTS(SELECT 1 FROM `user` WHERE id = #{userId})")
    boolean userExists(@Param("userId") Long userId);

    @Select("SELECT EXISTS(SELECT 1 FROM post WHERE id = #{postId})")
    boolean postExists(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET like_count = like_count + 1
            WHERE id = #{postId}
            """)
    int incrementLikeCount(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET like_count = IF(like_count > 0, like_count - 1, 0)
            WHERE id = #{postId}
            """)
    int decrementLikeCount(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET favorite_count = favorite_count + 1
            WHERE id = #{postId}
            """)
    int incrementFavoriteCount(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET favorite_count = IF(favorite_count > 0, favorite_count - 1, 0)
            WHERE id = #{postId}
            """)
    int decrementFavoriteCount(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET comment_count = comment_count + 1
            WHERE id = #{postId}
            """)
    int incrementCommentCount(@Param("postId") Long postId);

    @Update("""
            UPDATE post
            SET title = #{title},
                content = #{content},
                updated_at = #{updatedAt}
            WHERE id = #{postId}
              AND user_id = #{userId}
            """)
    int updatePostContent(
            @Param("postId") Long postId,
            @Param("userId") Long userId,
            @Param("title") String title,
            @Param("content") String content,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    @Update("DELETE FROM post_image WHERE post_id = #{postId}")
    int deletePostImages(@Param("postId") Long postId);

    @Select("""
            SELECT like_count
            FROM post
            WHERE id = #{postId}
            FOR UPDATE
            """)
    int selectLikeCountForUpdate(@Param("postId") Long postId);

    @Select("""
            SELECT favorite_count
            FROM post
            WHERE id = #{postId}
            FOR UPDATE
            """)
    int selectFavoriteCountForUpdate(@Param("postId") Long postId);

    long countPosts();

    long countPostsByUserId(@Param("userId") Long userId);

    long countFavoritePosts(@Param("userId") Long userId);

    List<PostListRow> selectPostPage(
            @Param("offset") long offset,
            @Param("limit") int limit,
            @Param("currentUserId") Long currentUserId
    );

    List<PostListRow> selectMyPostPage(
            @Param("offset") long offset,
            @Param("limit") int limit,
            @Param("userId") Long userId
    );

    List<PostListRow> selectFavoritePostPage(
            @Param("offset") long offset,
            @Param("limit") int limit,
            @Param("userId") Long userId
    );

    List<PostThumbnailRow> selectPostThumbnails(@Param("postIds") List<Long> postIds);

    PostDetailRow selectPostDetail(
            @Param("postId") Long postId,
            @Param("currentUserId") Long currentUserId
    );

    List<String> selectPostImageUrls(@Param("postId") Long postId);
}
