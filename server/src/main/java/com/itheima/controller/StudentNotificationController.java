package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.service.StudentToolService;
import com.itheima.vo.NotificationPageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/notifications")
public class StudentNotificationController {

    @Autowired
    private StudentToolService studentToolService;

    @GetMapping
    public Result<NotificationPageVO> list(@RequestAttribute("studentId") Long studentId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(studentToolService.listNotifications(studentId, page, pageSize));
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@RequestAttribute("studentId") Long studentId,
                                 @PathVariable Long id) {
        studentToolService.markNotificationRead(studentId, id);
        return Result.success();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllRead(@RequestAttribute("studentId") Long studentId) {
        studentToolService.markAllNotificationsRead(studentId);
        return Result.success();
    }
}
