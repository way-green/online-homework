package com.codehive.homework.controller;

import com.codehive.homework.common.PageResult;
import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.dto.AssignmentSaveRequest;
import com.codehive.homework.entity.Assignment;
import com.codehive.homework.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/assignments")
@Roles({"TEACHER", "ASSISTANT", "ADMIN"})
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;

    @GetMapping
    public Result<PageResult<Assignment>> list(@RequestParam(required = false) Long teachClassId,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "8") int size) {
        return Result.ok(assignmentService.pageAssignments(teachClassId, status, keyword, page, size));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(assignmentService.getDetail(id));
    }

    @PostMapping
    @Roles({"TEACHER", "ADMIN"})
    public Result<Assignment> create(@Valid @RequestBody AssignmentSaveRequest req) {
        return Result.ok(assignmentService.create(req));
    }

    @PutMapping("/{id}")
    @Roles({"TEACHER", "ADMIN"})
    public Result<Assignment> update(@PathVariable Long id, @Valid @RequestBody AssignmentSaveRequest req) {
        return Result.ok(assignmentService.update(id, req));
    }

    @PostMapping("/{id}/publish")
    @Roles({"TEACHER", "ADMIN"})
    public Result<Void> publish(@PathVariable Long id) {
        assignmentService.publish(id);
        return Result.ok();
    }

    @PostMapping("/{id}/close")
    @Roles({"TEACHER", "ADMIN"})
    public Result<Void> close(@PathVariable Long id) {
        assignmentService.close(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Roles({"TEACHER", "ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        assignmentService.delete(id);
        return Result.ok();
    }
}