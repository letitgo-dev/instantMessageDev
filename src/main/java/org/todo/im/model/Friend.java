package org.todo.im.model;

import lombok.Data;

import java.util.Date;

@Data
public class Friend {
    private Integer id;
    private String userId;
    private String friendId;
    private String status;
    private Date createdAt;
}

