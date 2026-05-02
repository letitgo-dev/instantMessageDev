package org.todo.im.handler;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.AttributeKey;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.todo.im.model.Group;
import org.todo.im.model.Message;
import org.todo.im.model.User;
import org.todo.im.service.MessageService;
import org.todo.im.service.UserService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ChannelHandler.Sharable
public class IMHandler extends SimpleChannelInboundHandler<String> {
    private static final Logger logger = LoggerFactory.getLogger(MessageService.class);
    private static final ChannelGroup channels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    private static final Map<String, Channel> userChannels = new ConcurrentHashMap<>();
    private static final AttributeKey<String> USER_ID = AttributeKey.valueOf("userId");

    @Autowired
    private UserService userService;

    @Autowired
    private MessageService messageService;

    private static final Map<String, Long> userLastSeenTime = new ConcurrentHashMap<>();

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        channels.add(ctx.channel());
        System.out.println("New connection from: " + ctx.channel().remoteAddress());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) {
        try {
            Message message = Message.fromJson(msg);
            System.out.println("Received message: " + message.getType());

            switch (message.getType()) {
                case "REGISTER":
                    handleRegister(ctx, message);
                    break;
                case "LOGIN":
                    handleLogin(ctx, message);
                    break;
                case "SEARCH_USER":
                    handleSearchUser(ctx, message);
                    break;
                case "ADD_FRIEND":
                    handleAddFriend(ctx, message);
                    break;
                case "FRIEND_LIST":
                    handleFriendList(ctx, message);
                    break;
                case "CREATE_GROUP":
                    handleCreateGroup(ctx, message);
                    break;
                case "JOIN_GROUP":
                    handleJoinGroup(ctx, message);
                    break;
                case "GROUP_LIST":
                    handleGroupList(ctx, message);
                    break;
                case "PRIVATE_CHAT":
                    handlePrivateChat(ctx, message);
                    break;
                case "GROUP_CHAT":
                    handleGroupChat(ctx, message);
                    break;
                case "HISTORY":
                    handleHistory(ctx, message);
                    break;
                case "MARK_READ":
                    handleMarkRead(ctx, message);
                    break;
                default:
                    sendError(ctx, "Unknown message type");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendError(ctx, "Error processing message: " + e.getMessage());
        }
    }

    private void handleRegister(ChannelHandlerContext ctx, Message message) {
        Map<String, Object> data = message.getDataMap();
        String username = (String) data.get("username");
        String password = (String) data.get("password");

        User user = userService.register(username, password);

        Message response = new Message();
        response.setType("REGISTER_RESP");

        if (user != null) {
            Map<String, Object> respData = new HashMap<>();
            respData.put("success", true);
            respData.put("userId", user.getUserId());
            respData.put("username", user.getUsername());
            response.setDataMap(respData);
            response.setContent("Registration successful");
        } else {
            Map<String, Object> respData = new HashMap<>();
            respData.put("success", false);
            response.setDataMap(respData);
            response.setContent("Username already exists");
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleLogin(ChannelHandlerContext ctx, Message message) {
        Map<String, Object> data = message.getDataMap();
        String username = (String) data.get("username");
        String password = (String) data.get("password");

        logger.info("Login request - Username: {}", username);
        User user = userService.login(username, password);

        Message response = new Message();
        response.setType("LOGIN_RESP");

        if (user != null) {
            String currentUserId = user.getUserId();
            ctx.channel().attr(USER_ID).set(currentUserId);
            userChannels.put(currentUserId, ctx.channel());

            // 璁板綍涓婄嚎鏃堕棿
            long loginTime = System.currentTimeMillis();
            userLastSeenTime.put(currentUserId, loginTime);

            Map<String, Object> respData = new HashMap<>();
            respData.put("success", true);
            respData.put("userId", user.getUserId());
            respData.put("username", user.getUsername());
            response.setDataMap(respData);
            response.setContent("Login successful");

            logger.info("User logged in - Username: {}, UserId: {}", username, user.getUserId());
            ctx.writeAndFlush(response.toJson() + "\n");

            // 1. 鎺ㄩ€佺绾挎秷鎭?
            pushOfflineMessages(ctx);

            // 2. 鎺ㄩ€佺兢鑱婄绾挎秷鎭?
            pushGroupOfflineMessages(ctx);

            // 3. 骞挎挱鍦ㄧ嚎鐘舵€?
            broadcastOnlineStatus(user.getUserId(), true);
            return;
        } else {
            Map<String, Object> respData = new HashMap<>();
            respData.put("success", false);
            response.setDataMap(respData);
            response.setContent("Invalid username or password");
            logger.warn("Login failed - Username: {}", username);
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    /**
     * 鎺ㄩ€佺鑱婄绾挎秷鎭?
     */
    private void pushOfflineMessages(ChannelHandlerContext ctx) {
        String currentUserId = currentUserId(ctx);
        List<Message> offlineMessages = messageService.getOfflineMessages(currentUserId);

        if (!offlineMessages.isEmpty()) {
            logger.info("Pushing {} offline messages to user: {}", offlineMessages.size(), currentUserId);

            for (Message msg : offlineMessages) {
                // 鏍囪涓哄凡璇?
                messageService.markAsRead(msg.getMessageId());
                // 鍙戦€佺绾挎秷鎭?
                msg.setType("OFFLINE_MESSAGE");
                ctx.writeAndFlush(msg.toJson() + "\n");
            }

            // 鍙戦€佺绾挎秷鎭帹閫佸畬鎴愰€氱煡
            Message completeMsg = new Message();
            completeMsg.setType("OFFLINE_PUSH_COMPLETE");
            completeMsg.setContent("All offline messages have been pushed");
            ctx.writeAndFlush(completeMsg.toJson() + "\n");
        }
    }

    /**
     * 鎺ㄩ€佺兢鑱婄绾挎秷鎭?
     */
    private void pushGroupOfflineMessages(ChannelHandlerContext ctx) {
        String currentUserId = currentUserId(ctx);
        List<Group> groups = userService.getGroups(currentUserId);
        Long lastSeen = userLastSeenTime.get(currentUserId);

        if (lastSeen == null) {
            lastSeen = System.currentTimeMillis();
        }

        for (Group group : groups) {
            List<Message> offlineGroupMessages = messageService.getGroupOfflineMessages(
                    group.getGroupId(), lastSeen
            );

            if (!offlineGroupMessages.isEmpty()) {
                logger.info("Pushing {} offline group messages to user: {}, Group: {}",
                        offlineGroupMessages.size(), currentUserId, group.getGroupName());

                for (Message msg : offlineGroupMessages) {
                    msg.setType("OFFLINE_GROUP_MESSAGE");
                    ctx.writeAndFlush(msg.toJson() + "\n");
                }
            }
        }
    }

    private void handleSearchUser(ChannelHandlerContext ctx, Message message) {
        String keyword = message.getContent();
        User user = userService.searchUser(keyword);

        Message response = new Message();
        response.setType("SEARCH_USER");

        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("userId", user.getUserId());
            data.put("username", user.getUsername());
            data.put("online", user.getOnline());
            response.setDataMap(data);
        } else {
            response.setContent("User not found");
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleAddFriend(ChannelHandlerContext ctx, Message message) {
        String friendId = message.getContent();
        String currentUserId = currentUserId(ctx);
        boolean success = userService.addFriend(currentUserId, friendId);

        Message response = new Message();
        response.setType("ADD_FRIEND_RESP");

        if (success) {
            response.setContent("Friend added successfully");
            Map<String, Object> data = new HashMap<>();
            data.put("success", true);
            response.setDataMap(data);

            // 閫氱煡鍙屾柟鏇存柊濂藉弸鍒楄〃
            notifyFriendListUpdate(currentUserId);
            notifyFriendListUpdate(friendId);
        } else {
            response.setContent("Failed to add friend");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            response.setDataMap(data);
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleFriendList(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        List<User> friends = userService.getFriends(currentUserId);

        Message response = new Message();
        response.setType("FRIEND_LIST_RESP");

        Map<String, Object> data = new HashMap<>();
        data.put("friends", friends);
        response.setDataMap(data);

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleCreateGroup(ChannelHandlerContext ctx, Message message) {
        String groupName = message.getContent();
        String currentUserId = currentUserId(ctx);
        Group group = userService.createGroup(groupName, currentUserId);

        Message response = new Message();
        response.setType("CREATE_GROUP_RESP");

        if (group != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("groupId", group.getGroupId());
            data.put("groupName", group.getGroupName());
            response.setDataMap(data);
            response.setContent("Group created successfully");

            notifyGroupListUpdate(currentUserId);
        } else {
            response.setContent("Failed to create group");
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleJoinGroup(ChannelHandlerContext ctx, Message message) {
        String groupId = message.getContent();
        String currentUserId = currentUserId(ctx);
        boolean success = userService.joinGroup(groupId, currentUserId);

        Message response = new Message();
        response.setType("JOIN_GROUP_RESP");

        if (success) {
            response.setContent("Joined group successfully");
            Map<String, Object> data = new HashMap<>();
            data.put("success", true);
            response.setDataMap(data);

            notifyGroupListUpdate(currentUserId);
        } else {
            response.setContent("Failed to join group");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            response.setDataMap(data);
        }

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleGroupList(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        List<Group> groups = userService.getGroups(currentUserId);

        Message response = new Message();
        response.setType("GROUP_LIST_RESP");

        Map<String, Object> data = new HashMap<>();
        data.put("groups", groups);
        response.setDataMap(data);

        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handlePrivateChat(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        String toUserId = message.getTo();
        String content = message.getContent();

        logger.info("Private chat - From: {}, To: {}, Content length: {}",
                currentUserId, toUserId, content != null ? content.length() : 0);

        Channel targetChannel = userChannels.get(toUserId);
        boolean isTargetOnline = (targetChannel != null && targetChannel.isActive());

        Message chatMsg = new Message();
        chatMsg.setType("PRIVATE_CHAT");
        chatMsg.setFrom(currentUserId);
        chatMsg.setTo(toUserId);
        chatMsg.setContent(content);
        chatMsg.setTimestamp(System.currentTimeMillis());
        messageService.saveMessage(chatMsg, isTargetOnline);

        // 鍙戦€佺粰鎺ユ敹鏂癸紙濡傛灉鍦ㄧ嚎锛?
        if (isTargetOnline) {
            targetChannel.writeAndFlush(chatMsg.toJson() + "\n");
            logger.debug("Private message sent (online) - From: {}, To: {}", currentUserId, toUserId);
        } else {
            logger.info("User offline, message saved as offline - To: {}", toUserId);

            Message offlineNotice = new Message();
            offlineNotice.setType("OFFLINE_NOTICE");
            offlineNotice.setContent("User is offline, message will be delivered when they come online");
            ctx.writeAndFlush(offlineNotice.toJson() + "\n");
        }

        // 鍙戦€佺‘璁ょ粰鍙戦€佹柟
        Message confirm = new Message();
        confirm.setType("PRIVATE_CHAT");
        confirm.setFrom("system");
        confirm.setContent(isTargetOnline ? "Message sent" : "Message saved as offline");
        ctx.writeAndFlush(confirm.toJson() + "\n");
    }

    private void handleGroupChat(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        String groupId = message.getTo();
        String content = message.getContent();

        logger.info("Group chat - From: {}, Group: {}, Content length: {}",
                currentUserId, groupId, content != null ? content.length() : 0);

        Group group = userService.getGroup(groupId);

        if (group != null) {
            Message groupMsg = new Message();
            groupMsg.setType("GROUP_CHAT");
            groupMsg.setFrom(currentUserId);
            groupMsg.setTo(groupId);
            groupMsg.setContent(content);
            groupMsg.setTimestamp(System.currentTimeMillis());
            messageService.saveMessage(groupMsg, true); // 缇よ亰娑堟伅鎬绘槸淇濆瓨

            // 鍙戦€佺粰缇ゅ唴褰撳墠鍦ㄧ嚎鐨勬垚鍛?
            List<String> members = userService.getGroupMembers(groupId);
            int sentCount = 0;
            int offlineCount = 0;

            for (String memberId : members) {
                if (!memberId.equals(currentUserId)) {
                    Channel memberChannel = userChannels.get(memberId);
                    if (memberChannel != null && memberChannel.isActive()) {
                        memberChannel.writeAndFlush(groupMsg.toJson() + "\n");
                        sentCount++;
                    } else {
                        offlineCount++;
                    }
                }
            }

            logger.info("Group message sent - Group: {}, Online: {}, Offline: {}",
                    groupId, sentCount, offlineCount);

            // 鍙戦€佺‘璁ょ粰鍙戦€佹柟
            Message confirm = new Message();
            confirm.setType("GROUP_CHAT");
            confirm.setFrom("system");
            confirm.setContent(String.format("Message sent to group %s (Online: %d, Offline: %d)",
                    group.getGroupName(), sentCount, offlineCount));
            ctx.writeAndFlush(confirm.toJson() + "\n");
        } else {
            logger.warn("Group not found - GroupId: {}", groupId);
            sendError(ctx, "Group not found");
        }
    }

    private void handleHistory(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        Map<String, Object> data = message.getDataMap();
        String chatType = (String) data.getOrDefault("chatType", "friend");
        String chatId = (String) data.get("chatId");
        int limit = 50;

        Object limitValue = data.get("limit");
        if (limitValue instanceof Number) {
            limit = ((Number) limitValue).intValue();
        }

        List<Message> messages = "group".equals(chatType)
                ? messageService.getGroupHistory(chatId, limit)
                : messageService.getChatHistory(currentUserId, chatId, limit);

        Message response = new Message();
        response.setType("HISTORY_RESP");
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("chatType", chatType);
        responseData.put("chatId", chatId);
        responseData.put("messages", messages);
        response.setDataMap(responseData);
        ctx.writeAndFlush(response.toJson() + "\n");
    }

    private void handleMarkRead(ChannelHandlerContext ctx, Message message) {
        String currentUserId = currentUserId(ctx);
        Map<String, Object> data = message.getDataMap();
        String fromId = (String) data.get("fromId");
        if (fromId != null && currentUserId != null) {
            messageService.markMessagesAsRead(fromId, currentUserId);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        String currentUserId = currentUserId(ctx);
        if (currentUserId != null) {
            // 璁板綍涓嬬嚎鏃堕棿锛堢敤浜庣兢鑱婄绾挎秷鎭級
            userLastSeenTime.put(currentUserId, System.currentTimeMillis());

            userService.logout(currentUserId);
            userChannels.remove(currentUserId);
            broadcastOnlineStatus(currentUserId, false);
            logger.info("User disconnected - UserId: {}", currentUserId);
        }
        channels.remove(ctx.channel());
        logger.info("Connection closed: {}", ctx.channel().remoteAddress());
    }

    private String currentUserId(ChannelHandlerContext ctx) {
        return ctx.channel().attr(USER_ID).get();
    }

    private void broadcastOnlineStatus(String userId, boolean online) {
        User user = userService.getUser(userId);
        if (user == null) return;

        Message statusMsg = new Message();
        statusMsg.setType("ONLINE_STATUS");
        statusMsg.setFrom(userId);
        statusMsg.setContent(online ? "online" : "offline");

        List<User> friends = userService.getFriends(userId);
        for (User friend : friends) {
            Channel friendChannel = userChannels.get(friend.getUserId());
            if (friendChannel != null && friendChannel.isActive()) {
                friendChannel.writeAndFlush(statusMsg.toJson() + "\n");
            }
        }
    }

    private void notifyFriendListUpdate(String userId) {
        Channel channel = userChannels.get(userId);
        if (channel != null && channel.isActive()) {
            List<User> friends = userService.getFriends(userId);
            Message response = new Message();
            response.setType("FRIEND_LIST_RESP");
            Map<String, Object> data = new HashMap<>();
            data.put("friends", friends);
            response.setDataMap(data);
            channel.writeAndFlush(response.toJson() + "\n");
        }
    }

    private void notifyGroupListUpdate(String userId) {
        Channel channel = userChannels.get(userId);
        if (channel != null && channel.isActive()) {
            List<Group> groups = userService.getGroups(userId);
            Message response = new Message();
            response.setType("GROUP_LIST_RESP");
            Map<String, Object> data = new HashMap<>();
            data.put("groups", groups);
            response.setDataMap(data);
            channel.writeAndFlush(response.toJson() + "\n");
        }
    }

    private void sendError(ChannelHandlerContext ctx, String errorMsg) {
        Message error = new Message();
        error.setType("ERROR");
        error.setContent(errorMsg);
        ctx.writeAndFlush(error.toJson() + "\n");
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}

