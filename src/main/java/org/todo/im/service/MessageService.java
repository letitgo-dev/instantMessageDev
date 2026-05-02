package org.todo.im.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.todo.im.mapper.MessageMapper;
import org.todo.im.model.Message;

import java.util.List;
import java.util.UUID;

@Service
public class MessageService {

    private static final Logger logger = LoggerFactory.getLogger(MessageService.class);

    @Autowired
    private MessageMapper messageMapper;

    @Transactional
    public void saveMessage(Message message, boolean isTargetOnline) {
        message.setMessageId(UUID.randomUUID().toString());

        // 濡傛灉鐩爣涓嶅湪绾匡紝鏍囪涓虹绾挎秷鎭?
        if (!isTargetOnline && "PRIVATE_CHAT".equals(message.getType())) {
            message.setIsOffline(true);
            logger.debug("Message saved as offline - From: {}, To: {}", message.getFrom(), message.getTo());
        }

        messageMapper.insert(message);
    }

    public List<Message> getChatHistory(String userId1, String userId2, int limit) {
        return messageMapper.getChatHistory(userId1, userId2, limit);
    }

    public List<Message> getGroupHistory(String groupId, int limit) {
        return messageMapper.getGroupHistory(groupId, limit);
    }

    public List<Message> getRecentMessages(int limit) {
        return messageMapper.getRecentMessages(limit);
    }

    public int getMessageCount() {
        return messageMapper.getMessageCount();
    }

    public List<Message> getOfflineMessages(String userId) {
        return messageMapper.getOfflineMessages(userId);
    }

    public List<Message> getGroupOfflineMessages(String groupId, long lastSeenTime) {
        return messageMapper.getGroupOfflineMessages(groupId, lastSeenTime);
    }

    @Transactional
    public void markAsRead(String messageId) {
        messageMapper.markAsRead(messageId);
    }

    @Transactional
    public void markMessagesAsRead(String fromId, String toId) {
        int count = messageMapper.markMessagesAsRead(fromId, toId);
        if (count > 0) {
            logger.debug("Marked {} messages as read - From: {}, To: {}", count, fromId, toId);
        }
    }

    public int getUnreadCount(String userId) {
        return messageMapper.getUnreadCount(userId);
    }

    public int getUnreadCountWithFriend(String userId, String friendId) {
        return messageMapper.getUnreadCountWithFriend(userId, friendId);
    }
}

