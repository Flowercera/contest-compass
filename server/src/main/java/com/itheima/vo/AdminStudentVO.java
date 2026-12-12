package com.itheima.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminStudentVO {
    private Long id;
    private String email;
    private String nickname;
    private String major;
    private String grade;
    private String education;
    private Integer status;
    private String selfDescription;
    private LocalDateTime createTime;
}
