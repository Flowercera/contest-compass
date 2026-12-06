package com.itheima.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class CompetitionSaveDTO {
    @NotBlank(message = "赛事名称不能为空")
    private String title;

    @NotBlank(message = "主办单位不能为空")
    private String organizer;

    /** 主办类型：1政府 2学会 3高校 4企业 5其他 */
    private Integer organizerType;

    @NotNull(message = "赛事级别不能为空")
    private Integer level;

    @NotNull(message = "赛事类别不能为空")
    private Integer category;

    private List<String> subjects;
    private String audience;
    private String gradeLimit;
    private String majorLimit;
    private String teamSize;
    private String fee;
    private String requirements;
    private String description;
    private String signupMethod;

    private LocalDate signupStart;
    private LocalDate deadline;
    private LocalDate contestStart;
    private LocalDate contestEnd;

    private String sourceUrl;
    /** 仅允许 http/https */
    private String officialUrl;
    /** 仅允许 http/https，为空时前端回退 officialUrl */
    private String signupUrl;

    /** AI 知识库语料文件名，只填文件名（如 cumcm-rules.md），留空表示暂无详细资料 */
    private String knowledgeFile;

    private List<String> tags;
}
