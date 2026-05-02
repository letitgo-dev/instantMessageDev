package org.todo.im.model;

import lombok.Data;

import java.util.Date;

@Data
public class Group {
    private String groupId;
    private String groupName;
    private String ownerId;
    private Date createdAt;
}

