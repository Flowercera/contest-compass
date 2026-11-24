package com.itheima.service;

import com.itheima.vo.FavoriteVO;
import com.itheima.vo.NotificationPageVO;

import java.util.List;

public interface StudentToolService {

    List<FavoriteVO> listFavorites(Long studentId);

    boolean isFavorited(Long studentId, Long competitionId);

    void addFavorite(Long studentId, Long competitionId);

    void removeFavorite(Long studentId, Long competitionId);

    NotificationPageVO listNotifications(Long studentId, int page, int pageSize);

    void markNotificationRead(Long studentId, Long notificationId);

    void markAllNotificationsRead(Long studentId);

    int scanDeadlineReminders();
}
