package com.hams.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.request.SpecializationRequest;
import com.hams.dto.response.SpecializationResponse;
import com.hams.service.SpecializationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class SpecializationController {

    private final SpecializationService specializationService;

    @GetMapping("/api/specializations")
    public List<SpecializationResponse> getAll() {
        return specializationService.getAll();
    }

    @PostMapping("/api/admin/specializations")
    @ResponseStatus(HttpStatus.CREATED)
    public SpecializationResponse create(@Valid @RequestBody SpecializationRequest request) {
        return specializationService.create(request);
    }

    @PutMapping("/api/admin/specializations/{id}")
    public SpecializationResponse update(@PathVariable Long id,
                                         @Valid @RequestBody SpecializationRequest request) {
        return specializationService.update(id, request);
    }
}