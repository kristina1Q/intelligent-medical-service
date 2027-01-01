package com.zhipeiyi.medical.service;

import com.zhipeiyi.medical.config.JwtUtil;
import com.zhipeiyi.medical.dto.AuthDtos;
import com.zhipeiyi.medical.entity.User;
import com.zhipeiyi.medical.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthDtos.AuthResult register(AuthDtos.RegisterRequest req) {
        String username = req.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("该用户名已被注册，请更换用户名");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName().trim());
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : "");
        user.setGender(req.getGender() != null && !req.getGender().isBlank() ? req.getGender() : "未知");
        user.setAge(req.getAge() != null ? req.getAge() : 25);
        user.setRole("PATIENT");
        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getId(), saved.getUsername(), saved.getRealName());
        return new AuthDtos.AuthResult(token, toProfile(saved));
    }

    public AuthDtos.AuthResult login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByUsername(req.getUsername().trim())
                .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRealName());
        return new AuthDtos.AuthResult(token, toProfile(user));
    }

    public AuthDtos.UserProfile getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        return toProfile(user);
    }

    private AuthDtos.UserProfile toProfile(User u) {
        return new AuthDtos.UserProfile(u.getId(), u.getUsername(), u.getRealName(), u.getPhone(), u.getGender(), u.getAge());
    }
}
