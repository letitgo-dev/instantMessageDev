package org.todo.im.model;

import lombok.Data;

import java.util.Date;

@Data
public class GroupMember {
    private Integer id;
    private String groupId;
    private String userId;
    private Date joinedAt;
}
