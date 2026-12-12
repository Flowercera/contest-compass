package com.itheima.controller;

import com.itheima.dto.StudentProfileUpdateDTO;
import com.itheima.pojo.Result;
import com.itheima.service.StudentProfileService;
import com.itheima.vo.StudentProfileVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/profile")
public class StudentProfileController {

    @Autowired
    private StudentProfileService studentProfileService;

    @GetMapping
    public Result<StudentProfileVO> get(@RequestAttribute("studentId") Long studentId) {
        return Result.success(studentProfileService.getProfile(studentId));
    }

    @PutMapping
    public Result<StudentProfileVO> update(@RequestAttribute("studentId") Long studentId,
                                           @Valid @RequestBody StudentProfileUpdateDTO dto) {
        return Result.success(studentProfileService.updateProfile(studentId, dto));
    }
}
