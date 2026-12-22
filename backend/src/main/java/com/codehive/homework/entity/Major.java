package com.codehive.homework.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Major {
    private Long id;
    private String code;
    private String name;
    private String college;
    private LocalDateTime createdAt;

    // 视图字段
    private Integer classCount;
    private Integer studentCount;
}