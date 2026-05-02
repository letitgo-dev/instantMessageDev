package org.todo.im.mapper;

import org.apache.ibatis.annotations.*;
import org.todo.im.model.User;

import java.util.List;

@Mapper
public interface UserMapper {

    @Insert("INSERT INTO `user` (user_id, username, password, online) VALUES (#{userId}, #{username}, #{password}, #{online})")
    int insert(User user);

    @Select("SELECT * FROM `user` WHERE username = #{username}")
    @Results(id = "userResult", value = {
            @Result(property = "userId", column = "user_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    User findByUsername(String username);

    @Select("SELECT * FROM `user` WHERE user_id = #{userId}")
    @ResultMap("userResult")
    User findByUserId(String userId);

    @Select("SELECT * FROM `user`")
    @ResultMap("userResult")
    List<User> findAll();

    @Select("SELECT COUNT(*) FROM `user`")
    int countAll();

    @Select("SELECT COUNT(*) FROM `user` WHERE online = true")
    int countOnline();

    @Update("UPDATE `user` SET online = #{online} WHERE user_id = #{userId}")
    int updateOnlineStatus(@Param("userId") String userId, @Param("online") Boolean online);

    @Select("SELECT COUNT(*) FROM `user` WHERE username = #{username}")
    int countByUsername(String username);

    @Select("SELECT MAX(CAST(user_id AS UNSIGNED)) FROM `user`")
    Integer getMaxUserId();

    @Select("SELECT * FROM `user` WHERE user_id IN (SELECT friend_id FROM `friend` WHERE user_id = #{userId})")
    @ResultMap("userResult")
    List<User> getFriends(@Param("userId") String userId);
}

