package com.bankcore.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class ProfileController {

    @GetMapping("/me")
    public Map<String, Object> profile(
            @AuthenticationPrincipal Jwt jwt) {

        return Map.of(
                "userId", jwt.getClaim("userId"),
                "email", jwt.getSubject(),
                "role", jwt.getClaimAsString("role"),
                "authenticated", true
        );
    }
}
