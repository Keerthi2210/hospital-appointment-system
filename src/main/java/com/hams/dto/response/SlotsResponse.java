package com.hams.dto.response;

import java.time.LocalDate;
import java.util.List;

public record SlotsResponse(
        Long doctorId,
        String doctorName,
        LocalDate date,
        Integer slotDurationMinutes,
        String message,
        List<SlotResponse> slots
) {
}