package com.itheima.service.impl;

import com.itheima.dto.StudentProfileUpdateDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.StudentMapper;
import com.itheima.pojo.Student;
import com.itheima.service.StudentProfileService;
import com.itheima.vo.StudentProfileVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentProfileServiceImpl implements StudentProfileService {

    @Autowired
    private StudentMapper studentMapper;

    @Override
    public StudentProfileVO getProfile(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException("用户不存在");
        }
        return toVO(student);
    }

    @Override
    @Transactional
    public StudentProfileVO updateProfile(Long studentId, StudentProfileUpdateDTO dto) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException("用户不存在");
        }
        student.setNickname(dto.getNickname().trim());
        student.setMajor(dto.getMajor().trim());
        student.setGrade(dto.getGrade().trim());
        student.setEducation(dto.getEducation().trim());
        // MyBatis-Plus 默认 NOT_NULL 策略会忽略 null，归一化为空串以便清空"我的现状"
        student.setSelfDescription(dto.getSelfDescription() == null ? "" : dto.getSelfDescription().trim());
        studentMapper.updateById(student);
        return toVO(student);
    }

    private StudentProfileVO toVO(Student student) {
        StudentProfileVO vo = new StudentProfileVO();
        vo.setId(student.getId());
        vo.setEmail(student.getEmail());
        vo.setNickname(student.getNickname());
        vo.setMajor(student.getMajor());
        vo.setGrade(student.getGrade());
        vo.setEducation(student.getEducation());
        vo.setSelfDescription(student.getSelfDescription());
        return vo;
    }
}
