package org.todo.im.model;

public enum MessageType {
    LOGIN,          // 鐧诲綍
    LOGIN_RESP,     // 鐧诲綍鍝嶅簲
    REGISTER,       // 娉ㄥ唽
    REGISTER_RESP,  // 娉ㄥ唽鍝嶅簲
    SEARCH_USER,    // 鎼滅储鐢ㄦ埛
    ADD_FRIEND,     // 娣诲姞濂藉弸
    ADD_FRIEND_RESP,// 娣诲姞濂藉弸鍝嶅簲
    FRIEND_LIST,    // 濂藉弸鍒楄〃
    FRIEND_LIST_RESP,// 濂藉弸鍒楄〃鍝嶅簲
    CREATE_GROUP,   // 鍒涘缓缇ょ粍
    CREATE_GROUP_RESP,// 鍒涘缓缇ょ粍鍝嶅簲
    JOIN_GROUP,     // 鍔犲叆缇ょ粍
    GROUP_LIST,     // 缇ょ粍鍒楄〃
    PRIVATE_CHAT,   // 绉佽亰娑堟伅
    GROUP_CHAT,     // 缇よ亰娑堟伅
    ONLINE_STATUS,  // 鍦ㄧ嚎鐘舵€?
    ERROR           // 閿欒娑堟伅
}

