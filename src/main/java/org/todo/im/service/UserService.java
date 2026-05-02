package org.todo.im.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.todo.im.mapper.FriendMapper;
import org.todo.im.mapper.GroupMapper;
import org.todo.im.mapper.MessageMapper;
import org.todo.im.mapper.UserMapper;
import org.todo.im.model.Friend;
import org.todo.im.model.Group;
import org.todo.im.model.GroupMember;
import org.todo.im.model.User;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FriendMapper friendMapper;

    @Autowired
    private GroupMapper groupMapper;

    @Autowired
    private MessageMapper messageMapper;

    private final ConcurrentHashMap<String, String> userSessions = new ConcurrentHashMap<>();

    private int userIdCounter = 1000;
    private int groupIdCounter = 2000;

    @PostConstruct
    public void afterPropertiesSet() {
        initCounters();
    }

    private void initCounters() {
        try {
            Integer maxUserId = userMapper.getMaxUserId();
            if (maxUserId != null && maxUserId > userIdCounter) {
                userIdCounter = maxUserId;
            }

            Integer maxGroupId = groupMapper.getMaxGroupId();
            if (maxGroupId != null && maxGroupId > groupIdCounter) {
                groupIdCounter = maxGroupId;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Transactional
    public User register(String username, String password) {
        try {
            if (userMapper.countByUsername(username) > 0) {
                return null;
            }

            String userId = String.valueOf(++userIdCounter);

            User user = new User();
            user.setUserId(userId);
            user.setUsername(username);
            user.setPassword(password);
            user.setOnline(false);

            userMapper.insert(user);
            return user;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public User login(String username, String password) {
        try {
            User user = userMapper.findByUsername(username);
            if (user != null && user.getPassword().equals(password)) {
                // 鏇存柊鍦ㄧ嚎鐘舵€?
                userMapper.updateOnlineStatus(user.getUserId(), true);
                user.setOnline(true);
                return user;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    @Transactional
    public void logout(String userId) {
        try {
            userMapper.updateOnlineStatus(userId, false);
            userSessions.remove(userId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public User searchUser(String keyword) {
        try {
            User user = userMapper.findByUserId(keyword);
            if (user == null) {
                user = userMapper.findByUsername(keyword);
            }
            return user;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 娣诲姞濂藉弸
     */
    @Transactional
    public boolean addFriend(String userId, String friendId) {
        try {
            // 涓嶈兘娣诲姞鑷繁涓哄ソ鍙?
            if (userId.equals(friendId)) {
                return false;
            }

            if (friendMapper.countFriendship(userId, friendId) > 0) {
                return false;
            }

            User friend = userMapper.findByUserId(friendId);
            if (friend == null) {
                return false;
            }

            // 娣诲姞鍙屽悜濂藉弸鍏崇郴
            Friend friend1 = new Friend();
            friend1.setUserId(userId);
            friend1.setFriendId(friendId);
            friend1.setStatus("accepted");

            Friend friend2 = new Friend();
            friend2.setUserId(friendId);
            friend2.setFriendId(userId);
            friend2.setStatus("accepted");

            friendMapper.insert(friend1);
            friendMapper.insert(friend2);

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<User> getFriends(String userId) {
        try {
            return friendMapper.getFriendUsers(userId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * 鍒犻櫎濂藉弸
     */
    @Transactional
    public boolean removeFriend(String userId, String friendId) {
        try {
            friendMapper.delete(userId, friendId);
            friendMapper.delete(friendId, userId);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 鍒涘缓缇ょ粍
     */
    @Transactional
    public Group createGroup(String groupName, String ownerId) {
        try {
            String groupId = String.valueOf(++groupIdCounter);

            // 鍒涘缓缇ょ粍
            Group group = new Group();
            group.setGroupId(groupId);
            group.setGroupName(groupName);
            group.setOwnerId(ownerId);

            groupMapper.insertGroup(group);

            // 娣诲姞缇や富涓烘垚鍛?
            GroupMember groupMember = new GroupMember();
            groupMember.setGroupId(groupId);
            groupMember.setUserId(ownerId);
            groupMapper.addMember(groupMember);

            return group;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 鍔犲叆缇ょ粍
     */
    @Transactional
    public boolean joinGroup(String groupId, String userId) {
        try {
            if (groupMapper.isMember(groupId, userId) > 0) {
                return false;
            }

            Group group = groupMapper.findGroupById(groupId);
            if (group == null) {
                return false;
            }

            // 娣诲姞鎴愬憳
            GroupMember groupMember = new GroupMember();
            groupMember.setGroupId(groupId);
            groupMember.setUserId(userId);
            groupMapper.addMember(groupMember);

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 閫€鍑虹兢缁?
     */
    @Transactional
    public boolean leaveGroup(String groupId, String userId) {
        try {
            // 缇や富涓嶈兘閫€鍑虹兢缁?
            Group group = groupMapper.findGroupById(groupId);
            if (group != null && group.getOwnerId().equals(userId)) {
                return false;
            }

            groupMapper.removeMember(groupId, userId);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Group> getGroups(String userId) {
        try {
            return groupMapper.findGroupsByUserId(userId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public Group getGroup(String groupId) {
        try {
            return groupMapper.findGroupById(groupId);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<String> getGroupMembers(String groupId) {
        try {
            return groupMapper.getMembers(groupId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public User getUser(String userId) {
        try {
            return userMapper.findByUserId(userId);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public User getUserByUsername(String username) {
        try {
            return userMapper.findByUsername(username);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<User> getAllUsers() {
        try {
            return userMapper.findAll();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public int getUserCount() {
        return userMapper.countAll();
    }

    public int getOnlineUserCount() {
        return userMapper.countOnline();
    }

    public List<Group> getAllGroups() {
        return groupMapper.findAll();
    }

    public int getTotalGroupCount() {
        return groupMapper.countAll();
    }

    public void updateUserOnlineStatus(String userId, boolean online) {
        try {
            userMapper.updateOnlineStatus(userId, online);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void addSession(String userId, String sessionId) {
        userSessions.put(userId, sessionId);
    }

    public String getSession(String userId) {
        return userSessions.get(userId);
    }

    public void removeSession(String userId) {
        userSessions.remove(userId);
    }

    public boolean areFriends(String userId1, String userId2) {
        try {
            return friendMapper.countFriendship(userId1, userId2) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<User> getOnlineFriends(String userId) {
        List<User> onlineFriends = new ArrayList<>();
        try {
            List<User> friends = getFriends(userId);
            for (User friend : friends) {
                if (friend.getOnline()) {
                    onlineFriends.add(friend);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return onlineFriends;
    }

    public boolean userExists(String userId) {
        try {
            return userMapper.findByUserId(userId) != null;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 妫€鏌ョ敤鎴峰悕鏄惁瀛樺湪
     */
    public boolean usernameExists(String username) {
        try {
            return userMapper.countByUsername(username) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public int getFriendCount(String userId) {
        try {
            return friendMapper.getFriendIds(userId).size();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public int getGroupCount(String userId) {
        try {
            return groupMapper.findGroupsByUserId(userId).size();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public Group searchGroup(String keyword) {
        try {
            Group group = groupMapper.findGroupById(keyword);
            if (group == null) {
                // TODO: 濡傛灉闇€瑕佹寜缇ゅ悕鎼滅储锛屽彲浠ユ坊鍔犵浉搴旂殑Mapper鏂规硶
                // group = groupMapper.findGroupByName(keyword);
            }
            return group;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Object> getAllConversations(String userId) {
        List<Object> conversations = new ArrayList<>();
        try {
            // 娣诲姞濂藉弸鍒楄〃
            conversations.addAll(getFriends(userId));
            // 娣诲姞缇ょ粍鍒楄〃
            conversations.addAll(getGroups(userId));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return conversations;
    }

    @Transactional
    public void setAllUsersOffline() {
        try {
            List<User> allUsers = getAllUsers();
            for (User user : allUsers) {
                userMapper.updateOnlineStatus(user.getUserId(), false);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

