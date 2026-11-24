package com.itheima.vo;

import com.itheima.pojo.Notification;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class NotificationPageVO {
    private long total;
    private long unreadCount;
    private List<Notification> rows;
}
