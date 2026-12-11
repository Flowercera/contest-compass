package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.ErrorLogMapper;
import com.itheima.pojo.ErrorLog;
import com.itheima.pojo.PageResult;
import com.itheima.service.ErrorLogService;
import com.itheima.utils.ErrorFingerprint;
import com.itheima.vo.ErrorLogVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;

@Slf4j
@Service
public class ErrorLogServiceImpl implements ErrorLogService {

    private static final String SERVICE_NAME = "server";
    private static final int EXCEPTION_TYPE_LIMIT = 200;
    private static final int MESSAGE_LIMIT = 1000;
    private static final int STACK_LIMIT = 8000;
    private static final int REQUEST_METHOD_LIMIT = 10;
    private static final int REQUEST_PATH_LIMIT = 500;

    @Autowired
    private ErrorLogMapper errorLogMapper;

    @Value("${error-log.retention-days:30}")
    private int retentionDays;

    @Override
    public void record(Throwable throwable, String requestMethod, String requestPath, Integer statusCode) {
        if (throwable == null) {
            return;
        }
        try {
            String exceptionType = throwable.getClass().getSimpleName();
            String rawMessage = throwable.getMessage() == null ? "" : throwable.getMessage();
            ErrorLog errorLog = new ErrorLog();
            errorLog.setFingerprint(ErrorFingerprint.of(
                    SERVICE_NAME, exceptionType, requestMethod, requestPath, rawMessage));
            errorLog.setService(SERVICE_NAME);
            errorLog.setExceptionType(truncate(exceptionType, EXCEPTION_TYPE_LIMIT));
            errorLog.setMessage(truncate(rawMessage, MESSAGE_LIMIT));
            errorLog.setStackTrace(stackTraceOf(throwable));
            errorLog.setRequestMethod(truncateNullable(requestMethod, REQUEST_METHOD_LIMIT));
            // 列宽 500，超长 URI 不截断会导致整条报错写库失败而被吞掉
            errorLog.setRequestPath(truncateNullable(requestPath, REQUEST_PATH_LIMIT));
            errorLog.setStatusCode(statusCode);
            errorLogMapper.upsert(errorLog);
        } catch (Exception e) {
            // 记录失败只打日志，绝不能在异常处理器里再抛异常
            log.error("写入报错日志失败", e);
        }
    }

    @Override
    public PageResult<ErrorLogVO> pageQuery(int page, int pageSize, String service, String keyword,
                                            Boolean unreadOnly, LocalDateTime startTime,
                                            LocalDateTime endTime) {
        LambdaQueryWrapper<ErrorLog> wrapper = new LambdaQueryWrapper<ErrorLog>()
                .orderByDesc(ErrorLog::getLastSeen)
                .orderByDesc(ErrorLog::getId);
        if (service != null && !service.isBlank()) {
            wrapper.eq(ErrorLog::getService, service);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(ErrorLog::getMessage, kw)
                    .or().like(ErrorLog::getExceptionType, kw)
                    .or().like(ErrorLog::getRequestPath, kw));
        }
        if (Boolean.TRUE.equals(unreadOnly)) {
            wrapper.eq(ErrorLog::getIsRead, false);
        }
        if (startTime != null) {
            wrapper.ge(ErrorLog::getLastSeen, startTime);
        }
        if (endTime != null) {
            wrapper.le(ErrorLog::getLastSeen, endTime);
        }
        IPage<ErrorLog> result = errorLogMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(item -> ErrorLogVO.of(item, false)).toList());
    }

    @Override
    public ErrorLogVO getDetail(Long id) {
        ErrorLog errorLog = errorLogMapper.selectById(id);
        if (errorLog == null) {
            throw new BusinessException("报错记录不存在");
        }
        return ErrorLogVO.of(errorLog, true);
    }

    @Override
    public long unreadCount() {
        return errorLogMapper.countUnread();
    }

    @Override
    public void markRead(Long id) {
        ErrorLog errorLog = errorLogMapper.selectById(id);
        if (errorLog == null) {
            throw new BusinessException("报错记录不存在");
        }
        if (!Boolean.TRUE.equals(errorLog.getIsRead())) {
            ErrorLog update = new ErrorLog();
            update.setId(id);
            update.setIsRead(true);
            errorLogMapper.updateById(update);
        }
    }

    @Override
    public void markAllRead() {
        errorLogMapper.markAllRead();
    }

    @Override
    @Scheduled(cron = "0 30 3 * * *")
    public void cleanupExpired() {
        try {
            int rows = errorLogMapper.deleteBefore(LocalDateTime.now().minusDays(retentionDays));
            if (rows > 0) {
                log.info("清理过期报错日志 {} 条", rows);
            }
        } catch (Exception e) {
            log.error("清理报错日志失败", e);
        }
    }

    private String stackTraceOf(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return truncate(writer.toString(), STACK_LIMIT);
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private String truncateNullable(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
