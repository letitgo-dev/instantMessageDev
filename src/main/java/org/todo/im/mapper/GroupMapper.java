package org.todo.im.mapper;

import org.apache.ibatis.annotations.*;
import org.todo.im.model.Group;
import org.todo.im.model.GroupMember;

import java.util.List;

@Mapper
public interface GroupMapper {

    @Insert("INSERT INTO `group_info` (group_id, group_name, owner_id) VALUES (#{groupId}, #{groupName}, #{ownerId})")
    int insertGroup(Group group);

    @Select("SELECT * FROM `group_info` WHERE group_id = #{groupId}")
    @Results({
            @Result(property = "groupId", column = "group_id"),
            @Result(property = "groupName", column = "group_name"),
            @Result(property = "ownerId", column = "owner_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    Group findGroupById(String groupId);

    @Select("SELECT g.* FROM `group_info` g INNER JOIN `group_member` gm ON g.group_id = gm.group_id WHERE gm.user_id = #{userId}")
    @Results({
            @Result(property = "groupId", column = "group_id"),
            @Result(property = "groupName", column = "group_name"),
            @Result(property = "ownerId", column = "owner_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    List<Group> findGroupsByUserId(String userId);

    @Select("SELECT * FROM `group_info` ORDER BY created_at DESC")
    @Results({
            @Result(property = "groupId", column = "group_id"),
            @Result(property = "groupName", column = "group_name"),
            @Result(property = "ownerId", column = "owner_id"),
            @Result(property = "createdAt", column = "created_at")
    })
    List<Group> findAll();

    @Select("SELECT COUNT(*) FROM `group_info`")
    int countAll();

    @Insert("INSERT INTO `group_member` (group_id, user_id) VALUES (#{groupId}, #{userId})")
    int addMember(GroupMember groupMember);

    @Delete("DELETE FROM `group_member` WHERE group_id = #{groupId} AND user_id = #{userId}")
    int removeMember(@Param("groupId") String groupId, @Param("userId") String userId);

    @Select("SELECT COUNT(*) FROM `group_member` WHERE group_id = #{groupId} AND user_id = #{userId}")
    int isMember(@Param("groupId") String groupId, @Param("userId") String userId);

    @Select("SELECT user_id FROM `group_member` WHERE group_id = #{groupId}")
    List<String> getMembers(String groupId);

    @Select("SELECT MAX(CAST(group_id AS UNSIGNED)) FROM `group_info`")
    Integer getMaxGroupId();
}

