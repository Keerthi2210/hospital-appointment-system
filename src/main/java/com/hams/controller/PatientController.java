package com.hams.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.request.RegisterPatientRequest;
import com.hams.dto.request.UpdatePatientProfileRequest;
import com.hams.dto.response.PatientResponse;
import com.hams.service.PatientService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @PostMapping("/api/patients/register")
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse register(@Valid @RequestBody RegisterPatientRequest request) {
        return patientService.register(request);
    }

    @GetMapping("/api/patients/profile")
    public PatientResponse getProfile(@AuthenticationPrincipal Jwt jwt) {
        return patientService.getProfile(Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/api/patients/profile")
    public PatientResponse updateProfile(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody UpdatePatientProfileRequest request) {
        return patientService.updateProfile(Long.valueOf(jwt.getSubject()), request);
    }
}