package com.itheima.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("error_log")
public class ErrorLog implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fingerprint;
    /** server / agent */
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
}
