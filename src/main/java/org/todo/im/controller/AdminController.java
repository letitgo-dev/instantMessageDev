package org.todo.im.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.todo.im.model.Group;
import org.todo.im.model.Message;
import org.todo.im.model.User;
import org.todo.im.service.MessageService;
import org.todo.im.service.UserService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private MessageService messageService;

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("userCount", userService.getUserCount());
        data.put("onlineUserCount", userService.getOnlineUserCount());
        data.put("groupCount", userService.getTotalGroupCount());
        data.put("messageCount", messageService.getMessageCount());
        data.put("recentMessages", messageService.getRecentMessages(12));
        return data;
    }

    @GetMapping("/users")
    public List<User> users() {
        List<User> users = userService.getAllUsers();
        users.forEach(user -> user.setPassword(null));
        return users;
    }

    @GetMapping("/groups")
    public List<Group> groups() {
        return userService.getAllGroups();
    }

    @GetMapping("/messages")
    public List<Message> messages(@RequestParam(defaultValue = "80") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return messageService.getRecentMessages(safeLimit);
    }
}

