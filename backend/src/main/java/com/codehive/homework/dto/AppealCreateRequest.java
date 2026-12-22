package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AppealCreateRequest {
    @NotNull(message = "提交记录不能为空")
    private Long submissionId;
    @NotNull(message = "请选择申诉的题目")
    private Long questionId;
    @NotBlank(message = "请填写申诉理由")
    @Size(max = 500, message = "申诉理由最多 500 字")
    private String reason;
}