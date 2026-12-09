package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.dto.LoginDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.AdminMapper;
import com.itheima.pojo.Admin;
import com.itheima.service.AdminService;
import com.itheima.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private JwtUtils jwtUtils;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public Map<String, Object> login(LoginDTO loginDTO) {
        Admin admin = adminMapper.selectOne(
                new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, loginDTO.getUsername()));
        if (admin == null || !passwordMatches(loginDTO.getPassword(), admin)) {
            throw new BusinessException("用户名或密码错误");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("adminId", admin.getId());
        claims.put("username", admin.getUsername());
        claims.put("tokenType", "admin");
        String token = jwtUtils.generateAdminToken(claims);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("realName", admin.getRealName());
        return result;
    }

    // 兼容历史 MD5 密码：校验通过后自动升级为 BCrypt
    private boolean passwordMatches(String rawPassword, Admin admin) {
        String stored = admin.getPassword();
        if (stored == null) {
            return false;
        }
        if (stored.startsWith("$2")) {
            return passwordEncoder.matches(rawPassword, stored);
        }
        String md5 = DigestUtils.md5DigestAsHex(rawPassword.getBytes(StandardCharsets.UTF_8));
        if (!stored.equalsIgnoreCase(md5)) {
            return false;
        }
        admin.setPassword(passwordEncoder.encode(rawPassword));
        adminMapper.updateById(admin);
        return true;
    }
}
