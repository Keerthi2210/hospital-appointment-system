package com.hams.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.response.DoctorResponse;
import com.hams.dto.response.PageResponse;
import com.hams.service.DoctorService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping("/api/doctors")
    public PageResponse<DoctorResponse> search(@RequestParam(required = false) String name,
                                               @RequestParam(required = false) Long specializationId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return doctorService.searchActive(name, specializationId, page, size);
    }

    @GetMapping("/api/doctors/{id}")
    public DoctorResponse getById(@PathVariable Long id) {
        return doctorService.getActiveById(id);
    }

    @GetMapping("/api/doctors/specialization/{name}")
    public List<DoctorResponse> getBySpecialization(@PathVariable String name) {
        return doctorService.findActiveBySpecializationName(name);
    }

    @GetMapping("/api/doctors/me")
    public DoctorResponse me(@AuthenticationPrincipal Jwt jwt) {
        return doctorService.getByUserId(Long.valueOf(jwt.getSubject()));
    }
}