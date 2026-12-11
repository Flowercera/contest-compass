package com.itheima.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.itheima.pojo.ErrorLog;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorLogVO {
    private Long id;
    private String service;
    private String exceptionType;
    private String message;
    private String stackTrace;
    private String requestMethod;
    private String requestPath;
    private Integer statusCode;
    private Integer occurrenceCount;
    private Boolean isRead;
    private LocalDateTime firstSeen;
    private LocalDateTime lastSeen;

    public static ErrorLogVO of(ErrorLog errorLog, boolean withStackTrace) {
        ErrorLogVO vo = new ErrorLogVO();
        vo.setId(errorLog.getId());
        vo.setService(errorLog.getService());
        vo.setExceptionType(errorLog.getExceptionType());
        vo.setMessage(errorLog.getMessage());
        vo.setStackTrace(withStackTrace ? errorLog.getStackTrace() : null);
        vo.setRequestMethod(errorLog.getRequestMethod());
        vo.setRequestPath(errorLog.getRequestPath());
        vo.setStatusCode(errorLog.getStatusCode());
        vo.setOccurrenceCount(errorLog.getOccurrenceCount());
        vo.setIsRead(errorLog.getIsRead());
        vo.setFirstSeen(errorLog.getFirstSeen());
        vo.setLastSeen(errorLog.getLastSeen());
        return vo;
    }
}
