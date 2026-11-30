package com.hams.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.request.AvailabilityRequest;
import com.hams.dto.request.BlockedDateRequest;
import com.hams.dto.response.AvailabilityResponse;
import com.hams.dto.response.BlockedDateResponse;
import com.hams.service.AvailabilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @PostMapping("/api/doctors/availability")
    @ResponseStatus(HttpStatus.CREATED)
    public AvailabilityResponse addAvailability(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.addAvailability(userId(jwt), request);
    }

    @GetMapping("/api/doctors/me/availability")
    public List<AvailabilityResponse> getMyAvailability(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getMyAvailability(userId(jwt));
    }

    @PutMapping("/api/doctors/availability/{id}")
    public AvailabilityResponse updateAvailability(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                   @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.updateAvailability(userId(jwt), id, request);
    }

    @DeleteMapping("/api/doctors/availability/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAvailability(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        availabilityService.deleteAvailability(userId(jwt), id);
    }

    @PostMapping("/api/doctors/blocked-dates")
    @ResponseStatus(HttpStatus.CREATED)
    public BlockedDateResponse addBlockedDate(@AuthenticationPrincipal Jwt jwt,
                                              @Valid @RequestBody BlockedDateRequest request) {
        return availabilityService.addBlockedDate(userId(jwt), request);
    }

    @GetMapping("/api/doctors/me/blocked-dates")
    public List<BlockedDateResponse> getMyBlockedDates(@AuthenticationPrincipal Jwt jwt) {
        return availabilityService.getMyUpcomingBlockedDates(userId(jwt));
    }

    @DeleteMapping("/api/doctors/blocked-dates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBlockedDate(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        availabilityService.deleteBlockedDate(userId(jwt), id);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}