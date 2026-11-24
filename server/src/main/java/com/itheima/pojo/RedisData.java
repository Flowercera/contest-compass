package com.itheima.pojo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class RedisData implements Serializable {
    private Object data;
    private LocalDateTime expireTime;
}
