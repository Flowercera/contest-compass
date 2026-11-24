package com.itheima.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CompetitionStatusDTO {
    /** 0=草稿 1=已发布 2=已截止 */
    @NotNull(message = "状态不能为空")
    private Integer status;
}
