package com.codehive.homework.controller;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.Result;
import com.codehive.homework.entity.Course;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.mapper.CourseMapper;
import com.codehive.homework.mapper.TeachClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class CommonController {

    private final CourseMapper courseMapper;
    private final TeachClassMapper teachClassMapper;

    @GetMapping("/courses")
    public Result<List<Course>> courses() {
        return Result.ok(courseMapper.listAll());
    }

    @GetMapping("/teach-classes")
    public Result<List<TeachClass>> teachClasses() {
        AuthContext.CurrentUser cur = AuthContext.get();
        List<TeachClass> list = switch (cur.role()) {
            case "ADMIN" -> teachClassMapper.listAll();
            case "TEACHER" -> teachClassMapper.listByTeacher(cur.id());
            case "ASSISTANT" -> teachClassMapper.listByAssistant(cur.id());
            default -> teachClassMapper.listByStudent(cur.id());
        };
        return Result.ok(list);
    }
}