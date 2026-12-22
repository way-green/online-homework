package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Assignment {
    private Long id;
    private Long teachClassId;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
    private Integer allowLate;
    private Integer latePenalty;
    private BigDecimal totalScore;
    private Integer shuffleQuestions;
    private String status;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;

    // 视图字段
    private String teachClassName;
    private String courseName;
    private String courseCode;
    private String teacherName;
    private Integer questionCount;
    private Integer studentCount;
    private Integer submittedCount;
    private Integer gradedCount;
    private Integer pendingCount;
    private Long submissionId;
    private String submissionStatus;
    private BigDecimal myScore;
    private BigDecimal myRawScore;
    private Integer myLate;
    private String displayStatus;
    private Integer myRank;
}