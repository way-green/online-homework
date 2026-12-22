package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class GradeLog {
    private Long id;
    private Long submissionId;
    private Long operatorId;
    private String operatorName;
    private String changeType;
    private BigDecimal oldScore;
    private BigDecimal newScore;
    private String reason;
    private LocalDateTime createdAt;
}