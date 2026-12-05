package com.hams.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hams.dto.response.NextAvailableResponse;
import com.hams.dto.response.SlotsResponse;
import com.hams.service.SlotService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class SlotController {

    private final SlotService slotService;

    @GetMapping("/api/doctors/{id}/availability")
    public SlotsResponse getSlots(@PathVariable Long id,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getSlots(id, date);
    }

    @GetMapping("/api/doctors/{id}/next-available")
    public NextAvailableResponse nextAvailable(@PathVariable Long id) {
        return slotService.nextAvailable(id);
    }
}