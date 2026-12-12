package com.itheima.service;

import com.itheima.dto.StudentProfileUpdateDTO;
import com.itheima.vo.StudentProfileVO;

public interface StudentProfileService {

    StudentProfileVO getProfile(Long studentId);

    StudentProfileVO updateProfile(Long studentId, StudentProfileUpdateDTO dto);
}
