package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank(message = "请输入用户名")
    @Size(min = 4, max = 20, message = "用户名长度需在 4-20 位之间")
    private String username;
    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
    private String password;
    @NotBlank(message = "请输入真实姓名")
    private String realName;
    @NotBlank(message = "请输入学号")
    private String studentNo;
    @NotNull(message = "请选择专业")
    private Long majorId;
    @NotNull(message = "请选择班级")
    private Long classId;
    private Integer gender;
    private String email;
    private String phone;
}