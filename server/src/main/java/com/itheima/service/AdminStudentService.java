package com.itheima.service;

import com.itheima.pojo.PageResult;
import com.itheima.vo.AdminStudentVO;

public interface AdminStudentService {

    PageResult<AdminStudentVO> pageQuery(int page, int pageSize, String keyword, Integer status);

    void updateStatus(Long id, Integer status);
}
