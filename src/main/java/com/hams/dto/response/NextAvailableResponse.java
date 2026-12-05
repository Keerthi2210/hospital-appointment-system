package com.hams.dto.response;

import java.time.LocalDate;

public record NextAvailableResponse(LocalDate date, int freeSlots, boolean today) {
}