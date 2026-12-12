package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.StudentMapper;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Student;
import com.itheima.service.AdminStudentService;
import com.itheima.vo.AdminStudentVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AdminStudentServiceImpl implements AdminStudentService {

    @Autowired
    private StudentMapper studentMapper;

    @Override
    public PageResult<AdminStudentVO> pageQuery(int page, int pageSize, String keyword, Integer status) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .orderByDesc(Student::getCreateTime)
                .orderByDesc(Student::getId);
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            String lowerKw = kw.toLowerCase(Locale.ROOT);
            wrapper.and(w -> w.like(Student::getNickname, kw)
                    .or().apply("lower(email) like {0}", "%" + lowerKw + "%"));
        }
        if (status != null) {
            wrapper.eq(Student::getStatus, status);
        }
        IPage<Student> result = studentMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(this::toVO).toList());
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        Student student = new Student();
        student.setId(id);
        student.setStatus(status);
        int rows = studentMapper.updateById(student);
        if (rows == 0) {
            throw new BusinessException("用户不存在");
        }
    }

    private AdminStudentVO toVO(Student student) {
        AdminStudentVO vo = new AdminStudentVO();
        vo.setId(student.getId());
        vo.setEmail(student.getEmail());
        vo.setNickname(student.getNickname());
        vo.setMajor(student.getMajor());
        vo.setGrade(student.getGrade());
        vo.setEducation(student.getEducation());
        vo.setStatus(student.getStatus());
        vo.setSelfDescription(student.getSelfDescription());
        vo.setCreateTime(student.getCreateTime());
        return vo;
    }
}
