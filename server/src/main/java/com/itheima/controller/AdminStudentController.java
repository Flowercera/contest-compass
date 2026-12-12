package com.itheima.controller;

import com.itheima.dto.StudentStatusDTO;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.AdminStudentService;
import com.itheima.vo.AdminStudentVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/students")
public class AdminStudentController {

    @Autowired
    private AdminStudentService adminStudentService;

    @GetMapping
    public Result<PageResult<AdminStudentVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        page = Math.max(page, 1);
        pageSize = Math.min(Math.max(pageSize, 1), 100);
        return Result.success(adminStudentService.pageQuery(page, pageSize, keyword, status));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StudentStatusDTO dto) {
        adminStudentService.updateStatus(id, dto.getStatus());
        return Result.success();
    }
}
