package org.todo.im.model;

import lombok.Data;

import java.util.Date;

@Data
public class User {
    private String userId;
    private String username;
    private String password;
    private Boolean online;
    private Date createdAt;
}

