package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Question {
    private Long id;
    private Long courseId;
    private Long knowledgePointId;
    private String type;
    private Integer difficulty;
    private String stem;
    private String optionsJson;
    private String answer;
    private String analysis;
    private BigDecimal defaultScore;
    private String language;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 视图字段
    private String courseName;
    private String knowledgePointName;
    private String creatorName;
}