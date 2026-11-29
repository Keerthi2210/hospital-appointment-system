package com.hams.controller;

import com.hams.dto.request.ChangeStatusRequest;
import com.hams.dto.request.CreateDoctorRequest;
import com.hams.dto.request.UpdateDoctorRequest;
import com.hams.dto.response.DoctorResponse;
import com.hams.dto.response.PageResponse;
import com.hams.service.DoctorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminDoctorController {

    private final DoctorService doctorService;

    @PostMapping("/api/admin/doctors")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorResponse create(@Valid @RequestBody CreateDoctorRequest request) {
        return doctorService.create(request);
    }

    @GetMapping("/api/admin/doctors")
    public PageResponse<DoctorResponse> listAll(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return doctorService.listAll(page, size);
    }

    @PutMapping("/api/admin/doctors/{id}")
    public DoctorResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDoctorRequest request) {
        return doctorService.update(id, request);
    }

    @PatchMapping("/api/admin/doctors/{id}/status")
    public DoctorResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return doctorService.changeStatus(id, request.status());
    }
}