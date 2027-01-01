package com.zhipeiyi.medical.controller;

import com.zhipeiyi.medical.dto.ApiResponse;
import com.zhipeiyi.medical.dto.AuthDtos;
import com.zhipeiyi.medical.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthDtos.AuthResult> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ApiResponse.ok("注册成功", authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.AuthResult> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserProfile> me(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return ApiResponse.ok(authService.getProfile(userId));
    }

    @PutMapping("/profile")
    public ApiResponse<AuthDtos.UserProfile> updateProfile(
            Authentication authentication,
            @Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        return ApiResponse.ok("个人资料保存成功", authService.updateProfile(userId, request));
    }
}
