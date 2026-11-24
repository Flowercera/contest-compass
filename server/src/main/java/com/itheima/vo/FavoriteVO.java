package com.itheima.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class FavoriteVO {
    private Long favoriteId;
    private Long competitionId;
    private String title;
    private String organizer;
    private Integer level;
    private Integer category;
    private LocalDate deadline;
    private Integer status;
    private LocalDateTime favoriteTime;
}
