package com.itheima.service;

import com.itheima.dto.ChangelogSaveDTO;
import com.itheima.pojo.Changelog;
import com.itheima.pojo.PageResult;

import java.util.List;

public interface ChangelogService {
    PageResult<Changelog> pageQuery(int page, int pageSize, String keyword, Integer status);

    Changelog getByIdForAdmin(Long id);

    Changelog create(ChangelogSaveDTO dto);

    Changelog update(Long id, ChangelogSaveDTO dto);

    void updateStatus(Long id, Integer status);

    void delete(Long id);

    List<Changelog> listPublished();
}
