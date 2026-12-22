package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.dto.TeachClassSaveRequest;
import com.codehive.homework.dto.UserSaveRequest;
import com.codehive.homework.entity.Clazz;
import com.codehive.homework.entity.Course;
import com.codehive.homework.entity.Major;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.entity.User;
import com.codehive.homework.service.AdminService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Roles("ADMIN")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // ---------- 专业 ----------
    @GetMapping("/majors")
    public Result<List<Major>> listMajors() {
        return Result.ok(adminService.listMajors());
    }

    @PostMapping("/majors")
    public Result<Major> createMajor(@RequestBody Major major) {
        major.setId(null);
        return Result.ok(adminService.saveMajor(major));
    }

    @PutMapping("/majors/{id}")
    public Result<Major> updateMajor(@PathVariable Long id, @RequestBody Major major) {
        major.setId(id);
        return Result.ok(adminService.saveMajor(major));
    }

    @DeleteMapping("/majors/{id}")
    public Result<Void> deleteMajor(@PathVariable Long id) {
        adminService.deleteMajor(id);
        return Result.ok();
    }

    // ---------- 班级 ----------
    @GetMapping("/classes")
    public Result<List<Clazz>> listClasses() {
        return Result.ok(adminService.listClasses());
    }

    @PostMapping("/classes")
    public Result<Clazz> createClass(@RequestBody Clazz clazz) {
        clazz.setId(null);
        return Result.ok(adminService.saveClass(clazz));
    }

    @PutMapping("/classes/{id}")
    public Result<Clazz> updateClass(@PathVariable Long id, @RequestBody Clazz clazz) {
        clazz.setId(id);
        return Result.ok(adminService.saveClass(clazz));
    }

    @DeleteMapping("/classes/{id}")
    public Result<Void> deleteClass(@PathVariable Long id) {
        adminService.deleteClass(id);
        return Result.ok();
    }

    // ---------- 课程 ----------
    @GetMapping("/courses")
    public Result<List<Course>> listCourses() {
        return Result.ok(adminService.listCourses());
    }

    @PostMapping("/courses")
    public Result<Course> createCourse(@RequestBody Course course) {
        course.setId(null);
        return Result.ok(adminService.saveCourse(course));
    }

    @PutMapping("/courses/{id}")
    public Result<Course> updateCourse(@PathVariable Long id, @RequestBody Course course) {
        course.setId(id);
        return Result.ok(adminService.saveCourse(course));
    }

    @DeleteMapping("/courses/{id}")
    public Result<Void> deleteCourse(@PathVariable Long id) {
        adminService.deleteCourse(id);
        return Result.ok();
    }

    // ---------- 用户 ----------
    @GetMapping("/users")
    public Result<List<User>> listUsers(@RequestParam(required = false) String role,
                                        @RequestParam(required = false) Long majorId,
                                        @RequestParam(required = false) Long classId,
                                        @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.listUsers(role, majorId, classId, keyword));
    }

    @PostMapping("/users")
    public Result<User> createUser(@Valid @RequestBody UserSaveRequest req) {
        return Result.ok(adminService.createUser(req));
    }

    @PutMapping("/users/{id}")
    public Result<User> updateUser(@PathVariable Long id, @Valid @RequestBody UserSaveRequest req) {
        return Result.ok(adminService.updateUser(id, req));
    }

    @PutMapping("/users/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminService.updateUserStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/users/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        adminService.resetPassword(id);
        return Result.ok();
    }

    // ---------- 教学班 ----------
    @GetMapping("/teach-classes")
    public Result<List<TeachClass>> listTeachClasses() {
        return Result.ok(adminService.listTeachClasses());
    }

    @GetMapping("/teach-classes/{id}")
    public Result<TeachClass> getTeachClass(@PathVariable Long id) {
        return Result.ok(adminService.getTeachClass(id));
    }

    @PostMapping("/teach-classes")
    public Result<TeachClass> createTeachClass(@Valid @RequestBody TeachClassSaveRequest req) {
        return Result.ok(adminService.saveTeachClass(req));
    }

    @PutMapping("/teach-classes/{id}")
    public Result<TeachClass> updateTeachClass(@PathVariable Long id, @Valid @RequestBody TeachClassSaveRequest req) {
        return Result.ok(adminService.updateTeachClass(id, req));
    }

    @DeleteMapping("/teach-classes/{id}")
    public Result<Void> deleteTeachClass(@PathVariable Long id) {
        adminService.deleteTeachClass(id);
        return Result.ok();
    }

    @GetMapping("/teach-classes/{id}/students")
    public Result<List<User>> listStudents(@PathVariable Long id) {
        return Result.ok(adminService.listClassStudents(id));
    }

    @PostMapping("/teach-classes/{id}/students/{studentId}")
    public Result<Void> addStudent(@PathVariable Long id, @PathVariable Long studentId) {
        adminService.addStudent(id, studentId);
        return Result.ok();
    }

    @DeleteMapping("/teach-classes/{id}/students/{studentId}")
    public Result<Void> removeStudent(@PathVariable Long id, @PathVariable Long studentId) {
        adminService.removeStudent(id, studentId);
        return Result.ok();
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.ok(adminService.options());
    }
}