package com.itheima.vo;

import lombok.Data;

@Data
public class StudentProfileVO {
    private Long id;
    private String email;
    private String nickname;
    private String major;
    private String grade;
    private String education;
    private String selfDescription;
}
