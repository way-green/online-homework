package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SubmissionAnswer {
    private Long id;
    private Long submissionId;
    private Long assignmentQuestionId;
    private String answerText;
    private Integer isCorrect;
    private BigDecimal score;
    private Integer graded;
    private String comment;

    // 视图字段（关联题目快照）
    private Long assignmentId;
    private String questionType;
    private String stem;
    private String optionsJson;
    private String correctAnswer;
    private String analysis;
    private String knowledgePointName;
    private String language;
    private BigDecimal maxScore;
    private Integer sortOrder;
}