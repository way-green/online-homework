package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Submission {
    private Long id;
    private Long assignmentId;
    private Long studentId;
    private String status;
    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private BigDecimal rawScore;
    private Integer isLate;
    private LocalDateTime submittedAt;
    private Long gradedBy;
    private LocalDateTime gradedAt;
    private String teacherComment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 视图字段
    private String studentName;
    private String studentNo;
    private String className;
    private String assignmentTitle;
    private String teachClassName;
    private String courseName;
    private BigDecimal assignmentTotalScore;
    private LocalDateTime deadline;
    private Integer allowLate;
    private Integer latePenalty;
    private Long teachClassId;
    private Long teacherId;
    private Long assistantId;
}