package com.itheima.service;

import com.itheima.pojo.PageResult;
import com.itheima.vo.ErrorLogVO;

import java.time.LocalDateTime;

public interface ErrorLogService {

    void record(Throwable throwable, String requestMethod, String requestPath, Integer statusCode);

    PageResult<ErrorLogVO> pageQuery(int page, int pageSize, String service, String keyword,
                                     Boolean unreadOnly, LocalDateTime startTime, LocalDateTime endTime);

    ErrorLogVO getDetail(Long id);

    long unreadCount();

    void markRead(Long id);

    void markAllRead();

    void cleanupExpired();
}
