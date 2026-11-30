package com.hams.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.hams.entity.DoctorAvailability;

public record AvailabilityResponse(
        Long availabilityId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        Integer slotDurationMinutes
) {

    public static AvailabilityResponse from(DoctorAvailability availability) {
        return new AvailabilityResponse(
                availability.getId(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getSlotDurationMinutes());
    }
}