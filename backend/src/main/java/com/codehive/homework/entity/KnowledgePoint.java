package com.codehive.homework.entity;

import lombok.Data;

@Data
public class KnowledgePoint {
    private Long id;
    private Long courseId;
    private String name;
    private String description;
    private Integer sortOrder;

    // 视图字段
    private String courseName;
    private Integer questionCount;
}