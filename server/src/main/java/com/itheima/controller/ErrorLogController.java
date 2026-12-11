package com.itheima.controller;

import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.ErrorLogService;
import com.itheima.vo.ErrorLogVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin/error-logs")
public class ErrorLogController {

    @Autowired
    private ErrorLogService errorLogService;

    @GetMapping
    public Result<PageResult<ErrorLogVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String service,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        page = Math.max(page, 1);
        pageSize = Math.min(Math.max(pageSize, 1), 100);
        return Result.success(errorLogService.pageQuery(
                page, pageSize, service, keyword, unreadOnly, startTime, endTime));
    }

    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(errorLogService.unreadCount());
    }

    @GetMapping("/{id}")
    public Result<ErrorLogVO> detail(@PathVariable Long id) {
        return Result.success(errorLogService.getDetail(id));
    }

    @PutMapping("/{id}/read")
    public Result<?> markRead(@PathVariable Long id) {
        errorLogService.markRead(id);
        return Result.success();
    }

    @PutMapping("/read-all")
    public Result<?> markAllRead() {
        errorLogService.markAllRead();
        return Result.success();
    }
}
