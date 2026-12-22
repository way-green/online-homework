package com.codehive.homework.controller;

import com.codehive.homework.common.Result;
import com.codehive.homework.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final AuthService authService;

    @GetMapping("/register-options")
    public Result<Map<String, Object>> registerOptions() {
        return Result.ok(authService.registerOptions());
    }
}