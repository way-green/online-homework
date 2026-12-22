package com.codehive.homework.dto;

import lombok.Data;

import java.util.List;

@Data
public class SubmissionSaveRequest {
    private List<AnswerItem> answers;

    @Data
    public static class AnswerItem {
        private Long assignmentQuestionId;
        private String answerText;
    }
}