package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.entity.Assignment;
import com.codehive.homework.service.AnalyticsService;
import com.codehive.homework.service.AssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
@Roles("STUDENT")
@RequiredArgsConstructor
public class StudentController {

    private final AssignmentService assignmentService;
    private final AnalyticsService analyticsService;

    @GetMapping("/assignments")
    public Result<List<Assignment>> assignments() {
        return Result.ok(assignmentService.listForStudent());
    }

    @GetMapping("/assignments/{id}")
    public Result<Map<String, Object>> assignmentDetail(@PathVariable Long id) {
        return Result.ok(assignmentService.studentDetail(id));
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(analyticsService.studentDashboard());
    }

    @GetMapping("/analytics")
    public Result<Map<String, Object>> analytics() {
        return Result.ok(analyticsService.studentAnalytics());
    }

    @GetMapping("/wrong-book")
    public Result<Map<String, Object>> wrongBook(@RequestParam(required = false) Long courseId) {
        return Result.ok(analyticsService.wrongBook(courseId));
    }
}