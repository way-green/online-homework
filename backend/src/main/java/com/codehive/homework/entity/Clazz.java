package com.codehive.homework.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Clazz {
    private Long id;
    private String code;
    private String name;
    private Integer grade;
    private Long majorId;
    private LocalDateTime createdAt;

    // 视图字段
    private String majorName;
    private Integer studentCount;
}