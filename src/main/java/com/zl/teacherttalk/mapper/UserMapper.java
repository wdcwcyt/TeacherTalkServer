package com.zl.teacherttalk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zl.teacherttalk.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("""
            SELECT id, phone, password_hash, nickname, avatar_url, role, status,
                   cancelled_at, created_at, updated_at
            FROM `user`
            WHERE phone = #{phone}
              AND status = 'ACTIVE'
            LIMIT 1
            """)
    User findByPhone(@Param("phone") String phone);

    @Select("""
            SELECT id
            FROM `user`
            WHERE id = #{userId}
              AND status = 'ACTIVE'
            LIMIT 1
            """)
    Long findActiveUserId(@Param("userId") Long userId);

    @Update("""
            UPDATE `user`
            SET avatar_url = #{avatarUrl},
                updated_at = #{updatedAt}
            WHERE id = #{userId}
              AND status = 'ACTIVE'
            """)
    int updateAvatarUrl(
            @Param("userId") Long userId,
            @Param("avatarUrl") String avatarUrl,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    @Update("""
            UPDATE `user`
            SET nickname = #{nickname},
                updated_at = #{updatedAt}
            WHERE id = #{userId}
              AND status = 'ACTIVE'
            """)
    int updateNickname(
            @Param("userId") Long userId,
            @Param("nickname") String nickname,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    @Update("""
            UPDATE `user`
            SET phone = NULL,
                password_hash = NULL,
                nickname = #{nickname},
                avatar_url = NULL,
                status = 'CANCELLED',
                cancelled_at = #{cancelledAt},
                updated_at = #{updatedAt}
            WHERE id = #{userId}
              AND status = 'ACTIVE'
            """)
    int cancelAccount(
            @Param("userId") Long userId,
            @Param("nickname") String nickname,
            @Param("cancelledAt") LocalDateTime cancelledAt,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}
