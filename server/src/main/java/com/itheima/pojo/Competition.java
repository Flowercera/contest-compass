package com.itheima.pojo;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "competition", autoResultMap = true)
public class Competition implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String organizer;
    /** 主办类型：1=政府 2=学会 3=高校 4=企业 5=其他 */
    private Integer organizerType;
    /** 级别：1=省级 2=国家级 3=国际级 */
    private Integer level;
    /** 类别：1=学科竞赛 2=创新创业 3=设计创意 4=文体活动 5=职业技能 6=其他 */
    private Integer category;
    /** 学科领域（受控词表） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> subjects;
    /** 状态：0=草稿 1=已发布 2=已截止 */
    private Integer status;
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
    private String officialUrl;
    private String signupUrl;
    /** AI 知识库语料文件名（agent-service/docs/knowledge 下），为空表示暂无详细资料 */
    private String knowledgeFile;
    /** 自由标签 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;
    private Long adminId;
    private Long viewCount;
    private LocalDateTime publishTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
