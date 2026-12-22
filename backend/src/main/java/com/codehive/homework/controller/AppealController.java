package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.common.Roles;
import com.codehive.homework.dto.AppealCreateRequest;
import com.codehive.homework.dto.AppealHandleRequest;
import com.codehive.homework.entity.Appeal;
import com.codehive.homework.service.AppealService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/appeals")
@RequiredArgsConstructor
public class AppealController {

    private final AppealService appealService;

    @PostMapping
    @Roles("STUDENT")
    public Result<Appeal> create(@Valid @RequestBody AppealCreateRequest req) {
        return Result.ok(appealService.create(req));
    }

    @GetMapping("/mine")
    @Roles("STUDENT")
    public Result<List<Appeal>> mine() {
        return Result.ok(appealService.myAppeals());
    }

    @GetMapping
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<List<Appeal>> list(@RequestParam(required = false) String status) {
        return Result.ok(appealService.listForHandler(status));
    }

    @PutMapping("/{id}/handle")
    @Roles({"TEACHER", "ASSISTANT", "ADMIN"})
    public Result<Appeal> handle(@PathVariable Long id, @Valid @RequestBody AppealHandleRequest req) {
        return Result.ok(appealService.handle(id, req));
    }
}