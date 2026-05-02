package org.todo.im.mapper;

import org.apache.ibatis.annotations.*;
import org.todo.im.model.Friend;
import org.todo.im.model.User;

import java.util.List;

@Mapper
public interface FriendMapper {

    @Insert("INSERT INTO `friend` (user_id, friend_id, status) VALUES (#{userId}, #{friendId}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Friend friend);

    @Select("SELECT COUNT(*) FROM `friend` WHERE user_id = #{userId} AND friend_id = #{friendId}")
    int countFriendship(@Param("userId") String userId, @Param("friendId") String friendId);

    @Select("SELECT friend_id FROM `friend` WHERE user_id = #{userId} AND status = 'accepted'")
    List<String> getFriendIds(String userId);

    @Delete("DELETE FROM `friend` WHERE user_id = #{userId} AND friend_id = #{friendId}")
    int delete(@Param("userId") String userId, @Param("friendId") String friendId);

    @Select("SELECT * FROM `friend` WHERE user_id = #{userId}")
    @Results({
            @Result(property = "userId", column = "user_id"),
            @Result(property = "friendId", column = "friend_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    List<Friend> getFriendsByUserId(String userId);

    @Select("SELECT u.* FROM `user` u INNER JOIN `friend` f ON u.user_id = f.friend_id WHERE f.user_id = #{userId}")
    @Results({
            @Result(property = "userId", column = "user_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    List<User> getFriendUsers(@Param("userId") String userId);
}

