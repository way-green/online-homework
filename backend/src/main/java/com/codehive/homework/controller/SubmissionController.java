package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.dto.GradeRequest;
import com.codehive.homework.dto.SubmissionSaveRequest;
import com.codehive.homework.entity.Submission;
import com.codehive.homework.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping("/{assignmentId}/draft")
    @Roles("STUDENT")
    public Result<Map<String, Object>> saveDraft(@PathVariable Long assignmentId,
                                                 @RequestBody SubmissionSaveRequest req) {
        return Result.ok(submissionService.saveDraft(assignmentId, req));
    }

    @PostMapping("/{assignmentId}/submit")
    @Roles("STUDENT")
    public Result<Map<String, Object>> submit(@PathVariable Long assignmentId,
                                              @RequestBody SubmissionSaveRequest req) {
        return Result.ok(submissionService.submit(assignmentId, req));
    }

    @GetMapping
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<List<Submission>> list(@RequestParam(required = false) Long assignmentId,
                                         @RequestParam(required = false) Long teachClassId,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword) {
        return Result.ok(submissionService.teacherSearch(assignmentId, teachClassId, status, keyword));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(submissionService.detail(id));
    }

    @PutMapping("/{id}/grade")
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<Submission> grade(@PathVariable Long id, @RequestBody GradeRequest req) {
        return Result.ok(submissionService.grade(id, req));
    }

    @GetMapping("/export")
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public ResponseEntity<byte[]> export(@RequestParam Long assignmentId) {
        byte[] data = submissionService.exportCsv(assignmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=assignment-" + assignmentId + "-scores.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(data);
    }
}