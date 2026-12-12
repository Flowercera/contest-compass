package com.itheima.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StudentRegisterDTO {
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 254, message = "邮箱过长")
    private String email;

    @NotBlank(message = "验证码不能为空")
    @Size(max = 6, message = "验证码长度不正确")
    private String code;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
    private String password;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称不能超过 20 个字符")
    private String nickname;

    @NotBlank(message = "专业不能为空")
    @Size(max = 100, message = "专业名称过长")
    private String major;

    @NotBlank(message = "年级不能为空")
    @Pattern(regexp = "^\\d{2}级$", message = "年级格式应为“XX级”，如 24级")
    private String grade;

    @NotBlank(message = "身份不能为空")
    @Pattern(regexp = "^(本科生|研究生|专科生)$", message = "身份只能是本科生、研究生或专科生")
    private String education;
}
