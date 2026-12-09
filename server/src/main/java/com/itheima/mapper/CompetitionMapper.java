package com.itheima.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.pojo.Competition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CompetitionMapper extends BaseMapper<Competition> {

    IPage<Competition> selectPageWithFilters(Page<Competition> page,
                                             @Param("keyword") String keyword,
                                             @Param("level") Integer level,
                                             @Param("category") Integer category,
                                             @Param("status") Integer status,
                                             @Param("sortByDeadline") String sortByDeadline);

    IPage<Competition> selectPublicPageWithFilters(Page<Competition> page,
                                                   @Param("keyword") String keyword,
                                                   @Param("level") Integer level,
                                                   @Param("category") Integer category,
                                                   @Param("sortBy") String sortBy);

    List<Competition> selectTimeline(@Param("statuses") List<Integer> statuses);

    int incrementViewCount(@Param("id") Long id);
}
