package com.codehive.homework.controller;

import com.codehive.homework.common.PageResult;
import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.entity.KnowledgePoint;
import com.codehive.homework.entity.Question;
import com.codehive.homework.service.QuestionService;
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

import java.util.List;

@RestController
@RequestMapping("/api")
@Roles({"TEACHER", "ADMIN"})
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @GetMapping("/knowledge-points")
    public Result<List<KnowledgePoint>> listKnowledgePoints(@RequestParam Long courseId) {
        return Result.ok(questionService.listKnowledgePoints(courseId));
    }

    @PostMapping("/knowledge-points")
    public Result<KnowledgePoint> createKnowledgePoint(@RequestBody KnowledgePoint kp) {
        kp.setId(null);
        return Result.ok(questionService.saveKnowledgePoint(kp));
    }

    @PutMapping("/knowledge-points/{id}")
    public Result<KnowledgePoint> updateKnowledgePoint(@PathVariable Long id, @RequestBody KnowledgePoint kp) {
        kp.setId(id);
        return Result.ok(questionService.saveKnowledgePoint(kp));
    }

    @DeleteMapping("/knowledge-points/{id}")
    public Result<Void> deleteKnowledgePoint(@PathVariable Long id) {
        questionService.deleteKnowledgePoint(id);
        return Result.ok();
    }

    @GetMapping("/questions")
    public Result<PageResult<Question>> listQuestions(@RequestParam(required = false) Long courseId,
                                                      @RequestParam(required = false) Long knowledgePointId,
                                                      @RequestParam(required = false) String type,
                                                      @RequestParam(required = false) Integer difficulty,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(questionService.pageQuestions(courseId, knowledgePointId, type, difficulty, keyword, page, size));
    }

    @GetMapping("/questions/{id}")
    public Result<Question> getQuestion(@PathVariable Long id) {
        return Result.ok(questionService.getQuestion(id));
    }

    @PostMapping("/questions")
    public Result<Question> createQuestion(@RequestBody Question question) {
        question.setId(null);
        return Result.ok(questionService.createQuestion(question));
    }

    @PutMapping("/questions/{id}")
    public Result<Question> updateQuestion(@PathVariable Long id, @RequestBody Question question) {
        return Result.ok(questionService.updateQuestion(id, question));
    }

    @DeleteMapping("/questions/{id}")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return Result.ok();
    }
}