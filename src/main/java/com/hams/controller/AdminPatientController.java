package com.hams.controller;

import com.hams.dto.request.ChangeStatusRequest;
import com.hams.dto.response.AdminPatientResponse;
import com.hams.dto.response.PageResponse;
import com.hams.service.AdminPatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminPatientController {

    private final AdminPatientService adminPatientService;

    @GetMapping("/api/admin/patients")
    public PageResponse<AdminPatientResponse> search(@RequestParam(required = false) String search,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return adminPatientService.search(search, page, size);
    }

    @PatchMapping("/api/admin/patients/{id}/status")
    public AdminPatientResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return adminPatientService.changeStatus(id, request.status());
    }
}