package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Appeal {
    private Long id;
    private Long submissionId;
    private Long studentId;
    private Long questionId;
    private String reason;
    private String status;
    private String reply;
    private BigDecimal adjustScore;
    private Long handledBy;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;

    // 视图字段
    private String studentName;
    private String studentNo;
    private String assignmentTitle;
    private BigDecimal assignmentTotalScore;
    private String questionStem;
    private String questionType;
    private BigDecimal maxScore;
    private BigDecimal oldScore;
    private String handlerName;
    private String courseName;
    private String teachClassName;
    private Long teachClassId;
}