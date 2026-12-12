package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.dto.StudentLoginDTO;
import com.itheima.dto.StudentRegisterDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.StudentMapper;
import com.itheima.pojo.Student;
import com.itheima.service.StudentAuthService;
import com.itheima.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class StudentAuthServiceImpl implements StudentAuthService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private JwtUtils jwtUtils;

    @Value("${student.register.fixed-code:123456}")
    private String fixedCode;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public Map<String, Object> register(StudentRegisterDTO dto) {
        if (!fixedCode.equals(dto.getCode() == null ? null : dto.getCode().trim())) {
            throw new BusinessException("验证码错误");
        }

        String email = normalizeEmail(dto.getEmail());
        Long exists = studentMapper.selectCount(
                new LambdaQueryWrapper<Student>().eq(Student::getEmail, email));
        if (exists > 0) {
            throw new BusinessException("邮箱已被注册");
        }

        Student student = new Student();
        student.setEmail(email);
        student.setPassword(passwordEncoder.encode(dto.getPassword()));
        student.setNickname(dto.getNickname().trim());
        student.setMajor(dto.getMajor().trim());
        student.setGrade(dto.getGrade().trim());
        student.setEducation(dto.getEducation().trim());

        try {
            studentMapper.insert(student);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("邮箱已被注册");
        }
        return buildLoginResult(student);
    }

    @Override
    public Map<String, Object> login(StudentLoginDTO dto) {
        Student student = studentMapper.selectOne(
                new LambdaQueryWrapper<Student>().eq(Student::getEmail, normalizeEmail(dto.getEmail())));
        if (student == null || !passwordEncoder.matches(dto.getPassword(), student.getPassword())) {
            throw new BusinessException("邮箱或密码错误");
        }
        // 密码正确后再校验状态，避免通过错误信息泄露账号是否存在
        if (student.getStatus() == null || student.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }
        return buildLoginResult(student);
    }

    @Override
    public Map<String, Object> sendEmailCode(String email) {
        Long exists = studentMapper.selectCount(
                new LambdaQueryWrapper<Student>().eq(Student::getEmail, normalizeEmail(email)));
        if (exists > 0) {
            throw new BusinessException("该邮箱已注册");
        }
        // 演示模式固定验证码；接入真实邮件后改为发送并返回空
        return Map.of("mockCode", fixedCode);
    }

    private Map<String, Object> buildLoginResult(Student student) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", student.getId());
        claims.put("email", student.getEmail());
        claims.put("nickname", student.getNickname());
        claims.put("tokenType", "student");

        Map<String, Object> user = new HashMap<>();
        user.put("id", student.getId());
        user.put("email", student.getEmail());
        user.put("nickname", student.getNickname());

        Map<String, Object> result = new HashMap<>();
        result.put("token", jwtUtils.generateStudentToken(claims));
        result.put("user", user);
        return result;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
