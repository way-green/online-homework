package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AssignmentSaveRequest {
    @NotNull(message = "请选择教学班")
    private Long teachClassId;
    @NotBlank(message = "请输入作业标题")
    private String title;
    private String description;
    @NotNull(message = "请选择开始时间")
    private LocalDateTime startTime;
    @NotNull(message = "请选择截止时间")
    private LocalDateTime deadline;
    private Integer allowLate = 0;
    private Integer latePenalty = 0;
    private Integer shuffleQuestions = 0;
    @NotEmpty(message = "请至少选择一道题目")
    private List<QuestionItem> questions;

    @Data
    public static class QuestionItem {
        @NotNull(message = "题目ID不能为空")
        private Long questionId;
        @NotNull(message = "分值不能为空")
        private BigDecimal score;
    }
}