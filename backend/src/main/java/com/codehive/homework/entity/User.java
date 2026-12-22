package com.codehive.homework.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String role;
    private String studentNo;
    private String staffNo;
    private Integer gender;
    private String email;
    private String phone;
    private Long majorId;
    private Long classId;
    private String title;
    private Integer status;
    private LocalDateTime createdAt;

    // 视图字段
    private String majorName;
    private String className;
}