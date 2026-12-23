package com.thunisoft.course.controller;

import com.thunisoft.course.dto.ChangePasswordReq;
import com.thunisoft.course.dto.LoginReq;
import com.thunisoft.course.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginReq req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        return authService.me();
    }

    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordReq req) {
        authService.changePassword(req);
        return ResponseEntity.noContent().build();
    }
}
