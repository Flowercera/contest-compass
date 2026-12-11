package com.itheima.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.pojo.ErrorLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface ErrorLogMapper extends BaseMapper<ErrorLog> {

    @Options(timeout = 2)
    int upsert(@Param("log") ErrorLog errorLog);

    long countUnread();

    int markAllRead();

    int deleteBefore(@Param("cutoff") LocalDateTime cutoff);
}
