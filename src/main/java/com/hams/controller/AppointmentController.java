package com.hams.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.request.BookAppointmentRequest;
import com.hams.dto.request.RescheduleRequest;
import com.hams.dto.response.AppointmentResponse;
import com.hams.service.AppointmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping("/api/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(@AuthenticationPrincipal Jwt jwt,
                                    @Valid @RequestBody BookAppointmentRequest request) {
        return appointmentService.book(userId(jwt), request);
    }

    @GetMapping("/api/appointments/my")
    public List<AppointmentResponse> getMine(@AuthenticationPrincipal Jwt jwt,
                                             @RequestParam(defaultValue = "upcoming") String type) {
        return appointmentService.getMyAppointments(userId(jwt), type);
    }

    @GetMapping("/api/appointments/{id}")
    public AppointmentResponse getOne(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return appointmentService.getMyAppointment(userId(jwt), id);
    }

    @PatchMapping("/api/appointments/{id}/cancel")
    public AppointmentResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return appointmentService.cancel(userId(jwt), id);
    }

    @PatchMapping("/api/appointments/{id}/reschedule")
    public AppointmentResponse reschedule(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                          @Valid @RequestBody RescheduleRequest request) {
        return appointmentService.reschedule(userId(jwt), id, request);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}