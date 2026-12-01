package com.hams.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.response.NotificationResponse;
import com.hams.service.NotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/api/notifications/my")
    public List<NotificationResponse> getMine(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getMine(Long.valueOf(jwt.getSubject()));
    }

    @PatchMapping("/api/notifications/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return notificationService.markRead(Long.valueOf(jwt.getSubject()), id);
    }
}