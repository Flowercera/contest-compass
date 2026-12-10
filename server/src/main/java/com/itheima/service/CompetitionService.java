package com.itheima.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itheima.dto.CompetitionSaveDTO;
import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;

import java.util.List;

public interface CompetitionService {
    IPage<Competition> pageQuery(int page, int pageSize, String keyword, Integer level,
                                  Integer category, Integer status, String sortByDeadline);

    Competition getById(Long id);

    Competition create(CompetitionSaveDTO dto, Long adminId);

    Competition update(Long id, CompetitionSaveDTO dto);

    void updateStatus(Long id, Integer status);

    void delete(Long id);

    IPage<Competition> publicPageQuery(int page, int pageSize, String keyword, Integer level,
                                        Integer category, String sortBy);

    PageResult<Competition> getPublicPage(int page, int pageSize, String keyword, Integer level,
                                           Integer category, String sortBy);

    boolean recordView(Long competitionId, Long userId, String clientIp);

    List<Competition> timeline();
}
