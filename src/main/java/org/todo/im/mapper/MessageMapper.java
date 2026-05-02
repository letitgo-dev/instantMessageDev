package org.todo.im.mapper;

import org.apache.ibatis.annotations.*;
import org.todo.im.model.Message;

import java.util.List;

@Mapper
public interface MessageMapper {

    @Insert("INSERT INTO `message` (message_id, from_id, to_id, message_type, content, timestamp, is_read, is_offline, received_at) " +
            "VALUES (#{messageId}, #{from}, #{to}, #{type}, #{content}, #{timestamp}, #{isRead}, #{isOffline}, #{receivedAt})")
    int insert(Message message);

    @Select("SELECT * FROM `message` WHERE (from_id = #{userId1} AND to_id = #{userId2}) " +
            "OR (from_id = #{userId2} AND to_id = #{userId1}) " +
            "ORDER BY timestamp DESC LIMIT #{limit}")
    @Results({
            @Result(property = "messageId", column = "message_id"),
            @Result(property = "from", column = "from_id"),
            @Result(property = "to", column = "to_id"),
            @Result(property = "type", column = "message_type"),
            @Result(property = "isRead", column = "is_read"),
            @Result(property = "isOffline", column = "is_offline"),
            @Result(property = "receivedAt", column = "received_at")
    })
    List<Message> getChatHistory(@Param("userId1") String userId1,
                                 @Param("userId2") String userId2,
                                 @Param("limit") int limit);

    @Select("SELECT * FROM `message` WHERE to_id = #{groupId} " +
            "AND message_type = 'GROUP_CHAT' " +
            "ORDER BY timestamp DESC LIMIT #{limit}")
    @Results({
            @Result(property = "messageId", column = "message_id"),
            @Result(property = "from", column = "from_id"),
            @Result(property = "to", column = "to_id"),
            @Result(property = "type", column = "message_type"),
            @Result(property = "isRead", column = "is_read"),
            @Result(property = "isOffline", column = "is_offline"),
            @Result(property = "receivedAt", column = "received_at")
    })
    List<Message> getGroupHistory(@Param("groupId") String groupId, @Param("limit") int limit);

    @Select("SELECT * FROM `message` ORDER BY timestamp DESC LIMIT #{limit}")
    @Results({
            @Result(property = "messageId", column = "message_id"),
            @Result(property = "from", column = "from_id"),
            @Result(property = "to", column = "to_id"),
            @Result(property = "type", column = "message_type"),
            @Result(property = "isRead", column = "is_read"),
            @Result(property = "isOffline", column = "is_offline"),
            @Result(property = "receivedAt", column = "received_at")
    })
    List<Message> getRecentMessages(@Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM `message`")
    int getMessageCount();

    @Select("SELECT * FROM `message` WHERE to_id = #{userId} " +
            "AND message_type = 'PRIVATE_CHAT' " +
            "AND is_offline = true " +
            "AND is_read = false " +
            "ORDER BY timestamp ASC")
    @Results({
            @Result(property = "messageId", column = "message_id"),
            @Result(property = "from", column = "from_id"),
            @Result(property = "to", column = "to_id"),
            @Result(property = "type", column = "message_type"),
            @Result(property = "isRead", column = "is_read"),
            @Result(property = "isOffline", column = "is_offline"),
            @Result(property = "receivedAt", column = "received_at")
    })
    List<Message> getOfflineMessages(String userId);

    @Select("SELECT * FROM `message` WHERE to_id = #{groupId} " +
            "AND message_type = 'GROUP_CHAT' " +
            "AND timestamp > #{lastSeenTime} " +
            "ORDER BY timestamp ASC")
    @Results({
            @Result(property = "messageId", column = "message_id"),
            @Result(property = "from", column = "from_id"),
            @Result(property = "to", column = "to_id"),
            @Result(property = "type", column = "message_type"),
            @Result(property = "isRead", column = "is_read"),
            @Result(property = "isOffline", column = "is_offline"),
            @Result(property = "receivedAt", column = "received_at")
    })
    List<Message> getGroupOfflineMessages(@Param("groupId") String groupId,
                                          @Param("lastSeenTime") long lastSeenTime);

    @Update("UPDATE `message` SET is_read = true WHERE message_id = #{messageId}")
    int markAsRead(String messageId);

    @Update("UPDATE `message` SET is_read = true WHERE from_id = #{fromId} AND to_id = #{toId} AND is_read = false")
    int markMessagesAsRead(@Param("fromId") String fromId, @Param("toId") String toId);

    @Select("SELECT COUNT(*) FROM `message` WHERE to_id = #{userId} AND is_read = false AND message_type = 'PRIVATE_CHAT'")
    int getUnreadCount(String userId);

    @Select("SELECT COUNT(*) FROM `message` WHERE from_id = #{friendId} AND to_id = #{userId} AND is_read = false")
    int getUnreadCountWithFriend(@Param("userId") String userId, @Param("friendId") String friendId);

    @Delete("DELETE FROM `message` WHERE is_read = true AND is_offline = true AND timestamp < #{beforeTime}")
    int deleteReadOfflineMessages(@Param("beforeTime") long beforeTime);
}

