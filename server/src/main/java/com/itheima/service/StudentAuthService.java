package com.itheima.service;

import com.itheima.dto.LoginDTO;
import com.itheima.dto.StudentRegisterDTO;

import java.util.Map;

public interface StudentAuthService {

    Map<String, Object> register(StudentRegisterDTO dto);

    Map<String, Object> login(LoginDTO dto);
}
