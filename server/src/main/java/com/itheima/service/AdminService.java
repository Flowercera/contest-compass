package com.itheima.service;

import com.itheima.dto.LoginDTO;

import java.util.Map;

public interface AdminService {
    Map<String, Object> login(LoginDTO loginDTO);
}
