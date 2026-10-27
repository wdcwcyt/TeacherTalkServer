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
            SELECT id, phone, password_hash, nickname, avatar_url, role, created_at, updated_at
            FROM `user`
            WHERE phone = #{phone}
            LIMIT 1
            """)
    User findByPhone(@Param("phone") String phone);

    @Update("""
            UPDATE `user`
            SET avatar_url = #{avatarUrl},
                updated_at = #{updatedAt}
            WHERE id = #{userId}
            """)
    int updateAvatarUrl(
            @Param("userId") Long userId,
            @Param("avatarUrl") String avatarUrl,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}
