package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.dto.LoginDTO;
import com.itheima.dto.StudentRegisterDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.StudentMapper;
import com.itheima.pojo.Student;
import com.itheima.service.StudentAuthService;
import com.itheima.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class StudentAuthServiceImpl implements StudentAuthService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private JwtUtils jwtUtils;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public Map<String, Object> register(StudentRegisterDTO dto) {
        Long exists = studentMapper.selectCount(
                new LambdaQueryWrapper<Student>().eq(Student::getUsername, dto.getUsername()));
        if (exists > 0) {
            throw new BusinessException("用户名已存在");
        }

        Student student = new Student();
        student.setUsername(dto.getUsername().trim());
        student.setPassword(passwordEncoder.encode(dto.getPassword()));
        student.setNickname(dto.getNickname().trim());
        student.setSchool(blankToNull(dto.getSchool()));
        student.setMajor(blankToNull(dto.getMajor()));
        student.setGrade(blankToNull(dto.getGrade()));

        try {
            studentMapper.insert(student);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("用户名已存在");
        }
        return buildLoginResult(student);
    }

    @Override
    public Map<String, Object> login(LoginDTO dto) {
        Student student = studentMapper.selectOne(
                new LambdaQueryWrapper<Student>().eq(Student::getUsername, dto.getUsername()));
        if (student == null || !passwordEncoder.matches(dto.getPassword(), student.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        return buildLoginResult(student);
    }

    private Map<String, Object> buildLoginResult(Student student) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", student.getId());
        claims.put("username", student.getUsername());
        claims.put("nickname", student.getNickname());
        claims.put("tokenType", "student");

        Map<String, Object> user = new HashMap<>();
        user.put("id", student.getId());
        user.put("username", student.getUsername());
        user.put("nickname", student.getNickname());

        Map<String, Object> result = new HashMap<>();
        result.put("token", jwtUtils.generateStudentToken(claims));
        result.put("user", user);
        return result;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
