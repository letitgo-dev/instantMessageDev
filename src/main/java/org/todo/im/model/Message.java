package org.todo.im.model;

import com.google.gson.Gson;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class Message {
    private Long id;
    private String messageId;
    private String from;
    private String to;
    private String type;  // PRIVATE_CHAT, GROUP_CHAT, OFFLINE_ACK
    private String content;
    private Long timestamp;
    private Boolean isRead;
    private Boolean isOffline;  // 鏄惁涓虹绾挎秷鎭?
    private Long receivedAt;    // 娑堟伅鎺ユ敹鏃堕棿
    private String data;        // 棰濆鏁版嵁锛圝SON鏍煎紡锛?

    private static final Gson gson = new Gson();

    public Message() {
        this.timestamp = System.currentTimeMillis();
        this.isRead = false;
        this.isOffline = false;
    }

    public String toJson() {
        return gson.toJson(this);
    }

    public static Message fromJson(String json) {
        return gson.fromJson(json, Message.class);
    }

    public Map<String, Object> getDataMap() {
        if (data == null || data.isEmpty()) {
            return new HashMap<>();
        }
        return gson.fromJson(data, Map.class);
    }

    public void setDataMap(Map<String, Object> dataMap) {
        if (dataMap == null) {
            this.data = null;
        } else {
            this.data = gson.toJson(dataMap);
        }
    }
}

