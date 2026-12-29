package com.jxust.homework.controller;

import com.jxust.homework.common.Result;
import com.jxust.homework.dto.LoginRequest;
import com.jxust.homework.dto.PasswordRequest;
import com.jxust.homework.dto.ProfileRequest;
import com.jxust.homework.security.UserContext;
import com.jxust.homework.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        return Result.ok(authService.getUserInfo(UserContext.requireUserId()));
    }

    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordRequest req) {
        authService.updatePassword(UserContext.requireUserId(), req);
        return Result.ok();
    }

    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@Valid @RequestBody ProfileRequest req) {
        return Result.ok(authService.updateProfile(UserContext.requireUserId(), req));
    }
}