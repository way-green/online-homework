package com.codehive.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class TeachClassSaveRequest {
    @NotBlank(message = "请输入教学班编号")
    private String code;
    @NotBlank(message = "请输入教学班名称")
    private String name;
    @NotNull(message = "请选择课程")
    private Long courseId;
    @NotBlank(message = "请选择学期")
    private String semester;
    @NotNull(message = "请选择授课教师")
    private Long teacherId;
    private Long assistantId;
    private Integer status = 1;
    private List<Long> clazzIds;
}