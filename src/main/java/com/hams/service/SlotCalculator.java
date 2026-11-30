package com.hams.service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.hams.dto.response.SlotResponse;

public final class SlotCalculator {

    public record BookedTime(LocalTime start, LocalTime end) {
    }

    private SlotCalculator() {
    }

    public static List<SlotResponse> calculate(LocalTime workStart, LocalTime workEnd, int durationMinutes,
                                               List<BookedTime> booked, boolean isToday, LocalTime now) {
        List<SlotResponse> slots = new ArrayList<>();
        int startMinute = workStart.toSecondOfDay() / 60;
        int endMinute = workEnd.toSecondOfDay() / 60;

        for (int minute = startMinute; minute + durationMinutes <= endMinute; minute += durationMinutes) {
            LocalTime slotStart = LocalTime.ofSecondOfDay(minute * 60L);
            LocalTime slotEnd = LocalTime.ofSecondOfDay((minute + durationMinutes) * 60L);

            boolean overlapsBooking = booked.stream()
                    .anyMatch(b -> b.start().isBefore(slotEnd) && slotStart.isBefore(b.end()));
            boolean alreadyPassed = isToday && !slotStart.isAfter(now);

            slots.add(new SlotResponse(slotStart, slotEnd, !overlapsBooking && !alreadyPassed));
        }
        return slots;
    }
}