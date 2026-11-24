package com.itheima.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.pojo.UserFavorite;
import com.itheima.vo.FavoriteVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {

    List<FavoriteVO> selectFavoriteVOs(@Param("userId") Long userId);

    int insertFavoriteIgnore(@Param("userId") Long userId,
                             @Param("competitionId") Long competitionId);
}
