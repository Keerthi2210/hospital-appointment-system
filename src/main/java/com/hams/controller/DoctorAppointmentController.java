package com.hams.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.request.UpdateAppointmentStatusRequest;
import com.hams.dto.response.AppointmentResponse;
import com.hams.entity.AppointmentStatus;
import com.hams.service.AppointmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DoctorAppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping("/api/doctors/me/appointments")
    public List<AppointmentResponse> getMyAppointments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) AppointmentStatus status) {
        return appointmentService.getDoctorAppointments(Long.valueOf(jwt.getSubject()), date, status);
    }

    @PatchMapping("/api/doctors/me/appointments/{id}/status")
    public AppointmentResponse updateStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                            @Valid @RequestBody UpdateAppointmentStatusRequest request) {
        return appointmentService.updateStatusByDoctor(Long.valueOf(jwt.getSubject()), id, request.status());
    }
}