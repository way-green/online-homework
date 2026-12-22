package com.codehive.homework.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class TeachClass {
    private Long id;
    private String code;
    private String name;
    private Long courseId;
    private String semester;
    private Long teacherId;
    private Long assistantId;
    private Integer status;
    private LocalDateTime createdAt;

    // 视图字段
    private String courseName;
    private String courseCode;
    private BigDecimal credit;
    private String teacherName;
    private String assistantName;
    private Integer studentCount;
    private Integer assignmentCount;
    private List<Long> clazzIds;
}