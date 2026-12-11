package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.CompetitionMapper;
import com.itheima.mapper.NotificationMapper;
import com.itheima.mapper.UserFavoriteMapper;
import com.itheima.pojo.Competition;
import com.itheima.pojo.Notification;
import com.itheima.pojo.UserFavorite;
import com.itheima.service.ErrorLogService;
import com.itheima.service.StudentToolService;
import com.itheima.vo.FavoriteVO;
import com.itheima.vo.NotificationPageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class StudentToolServiceImpl implements StudentToolService {

    @Autowired
    private CompetitionMapper competitionMapper;

    @Autowired
    private UserFavoriteMapper favoriteMapper;

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private ErrorLogService errorLogService;

    @Override
    public List<FavoriteVO> listFavorites(Long studentId) {
        return favoriteMapper.selectFavoriteVOs(studentId);
    }

    @Override
    public boolean isFavorited(Long studentId, Long competitionId) {
        return favoriteMapper.selectCount(favoriteWrapper(studentId, competitionId)) > 0;
    }

    @Override
    public void addFavorite(Long studentId, Long competitionId) {
        ensurePublicCompetition(competitionId);
        favoriteMapper.insertFavoriteIgnore(studentId, competitionId);
    }

    @Override
    public void removeFavorite(Long studentId, Long competitionId) {
        favoriteMapper.delete(favoriteWrapper(studentId, competitionId));
    }

    @Override
    public NotificationPageVO listNotifications(Long studentId, int page, int pageSize) {
        Page<Notification> p = new Page<>(page, pageSize);
        IPage<Notification> result = notificationMapper.selectPage(p,
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, studentId)
                        .orderByDesc(Notification::getCreateTime)
                        .orderByDesc(Notification::getId));
        long unreadCount = notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, studentId)
                        .eq(Notification::getIsRead, false));
        return new NotificationPageVO(result.getTotal(), unreadCount, result.getRecords());
    }

    @Override
    public void markNotificationRead(Long studentId, Long notificationId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null || !studentId.equals(notification.getUserId())) {
            throw new BusinessException("站内信不存在");
        }
        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notificationMapper.updateById(notification);
        }
    }

    @Override
    public void markAllNotificationsRead(Long studentId) {
        Notification update = new Notification();
        update.setIsRead(true);
        notificationMapper.update(update, new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, studentId)
                .eq(Notification::getIsRead, false));
    }

    @Override
    @Scheduled(cron = "0 0 8 * * *")
    public int scanDeadlineReminders() {
        try {
            int rows = notificationMapper.insertDeadlineReminders();
            if (rows > 0) {
                log.info("生成截止提醒站内信 {} 条", rows);
            }
            return rows;
        } catch (RuntimeException e) {
            log.error("生成截止提醒失败", e);
            errorLogService.record(e, null, null, null);
            throw e;
        }
    }

    private LambdaQueryWrapper<UserFavorite> favoriteWrapper(Long studentId, Long competitionId) {
        return new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, studentId)
                .eq(UserFavorite::getCompetitionId, competitionId);
    }

    private void ensurePublicCompetition(Long competitionId) {
        Competition competition = competitionMapper.selectById(competitionId);
        if (competition == null
                || (competition.getStatus() != 1 && competition.getStatus() != 2)) {
            throw new BusinessException("赛事不存在");
        }
    }
}
