package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AppealHandleRequest {
    /** true=同意改分，false=驳回 */
    private Boolean accept;
    @NotBlank(message = "请填写处理意见")
    private String reply;
    private BigDecimal adjustScore;
}