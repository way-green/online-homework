package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AssignmentQuestion {
    private Long id;
    private Long assignmentId;
    private Long questionId;
    private String type;
    private Long knowledgePointId;
    private String knowledgePointName;
    private Integer difficulty;
    private String stem;
    private String optionsJson;
    private String answer;
    private String analysis;
    private String language;
    private BigDecimal score;
    private Integer sortOrder;
}