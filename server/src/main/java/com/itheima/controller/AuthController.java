package com.itheima.controller;

import com.itheima.dto.LoginDTO;
import com.itheima.pojo.Result;
import com.itheima.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AuthController {

    @Autowired
    private AdminService adminService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginDTO loginDTO) {
        Map<String, Object> data = adminService.login(loginDTO);
        return Result.success(data);
    }
}
