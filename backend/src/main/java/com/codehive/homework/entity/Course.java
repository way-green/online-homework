package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Course {
    private Long id;
    private String code;
    private String name;
    private BigDecimal credit;
    private String category;
    private String description;
    private LocalDateTime createdAt;

    // 视图字段
    private Integer teachClassCount;
    private Integer questionCount;
}