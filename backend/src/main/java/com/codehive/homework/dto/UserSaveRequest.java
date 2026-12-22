package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserSaveRequest {
    private String username;
    private String password;
    @NotBlank(message = "请输入姓名")
    private String realName;
    @NotBlank(message = "请选择角色")
    private String role;
    private String studentNo;
    private String staffNo;
    private Integer gender = 1;
    private String email;
    private String phone;
    private Long majorId;
    private Long classId;
    private String title;
    private Integer status = 1;
}