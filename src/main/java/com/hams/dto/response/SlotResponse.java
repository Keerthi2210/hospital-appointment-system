package com.hams.dto.response;

import java.time.LocalTime;

public record SlotResponse(LocalTime startTime, LocalTime endTime, boolean available) {
}