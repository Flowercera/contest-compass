package com.itheima.controller;

import com.itheima.dto.LoginDTO;
import com.itheima.dto.StudentRegisterDTO;
import com.itheima.pojo.Result;
import com.itheima.service.StudentAuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentAuthController {

    @Autowired
    private StudentAuthService studentAuthService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody StudentRegisterDTO dto) {
        return Result.success(studentAuthService.register(dto));
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(studentAuthService.login(dto));
    }
}
