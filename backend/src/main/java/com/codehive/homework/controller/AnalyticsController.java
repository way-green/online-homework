package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/class/{teachClassId}")
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<Map<String, Object>> classOverview(@PathVariable Long teachClassId) {
        return Result.ok(analyticsService.classOverview(teachClassId));
    }

    @GetMapping("/assignment/{assignmentId}/questions")
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<List<Map<String, Object>>> questionStats(@PathVariable Long assignmentId) {
        return Result.ok(analyticsService.assignmentQuestionStats(assignmentId));
    }

    @GetMapping("/admin/dashboard")
    @Roles("ADMIN")
    public Result<Map<String, Object>> adminDashboard() {
        return Result.ok(analyticsService.adminDashboard());
    }

    @GetMapping("/teacher/dashboard")
    @Roles({"TEACHER", "ASSISTANT"})
    public Result<Map<String, Object>> teacherDashboard() {
        return Result.ok(analyticsService.teacherDashboard());
    }
}