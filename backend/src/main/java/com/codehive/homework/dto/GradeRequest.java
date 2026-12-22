package com.codehive.homework.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class GradeRequest {
    private String teacherComment;
    /** 是否完成批改（true：状态置为 GRADED 并通知学生；false：仅暂存） */
    private Boolean finish = true;
    private List<GradeItem> answers;

    @Data
    public static class GradeItem {
        private Long answerId;
        private BigDecimal score;
        private String comment;
    }
}