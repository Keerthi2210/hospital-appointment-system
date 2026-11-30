package com.hams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hams.dto.response.SlotResponse;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlotCalculatorTest {

    private static LocalTime t(String time) {
        return LocalTime.parse(time);
    }

    @Test
    void createsEqualSlotsAcrossTheWorkingWindow() {
        List<SlotResponse> slots = SlotCalculator.calculate(t("09:00"), t("11:00"), 30, List.of(), false, t("08:00"));

        assertEquals(4, slots.size());
        assertEquals(t("09:00"), slots.get(0).startTime());
        assertEquals(t("11:00"), slots.get(3).endTime());
        assertTrue(slots.stream().allMatch(SlotResponse::available));
    }

    @Test
    void marksBookedSlotAsUnavailable() {
        List<SlotCalculator.BookedTime> booked = List.of(new SlotCalculator.BookedTime(t("09:30"), t("10:00")));

        List<SlotResponse> slots = SlotCalculator.calculate(t("09:00"), t("11:00"), 30, booked, false, t("08:00"));

        assertTrue(slots.get(0).available());
        assertFalse(slots.get(1).available());
        assertTrue(slots.get(2).available());
    }

    @Test
    void marksPastSlotsUnavailableWhenDateIsToday() {
        List<SlotResponse> slots = SlotCalculator.calculate(t("09:00"), t("11:00"), 30, List.of(), true, t("10:00"));

        assertFalse(slots.get(0).available());
        assertFalse(slots.get(1).available());
        assertFalse(slots.get(2).available());
        assertTrue(slots.get(3).available());
    }

    @Test
    void neverCreatesASlotThatCrossesMidnight() {
        List<SlotResponse> slots = SlotCalculator.calculate(t("22:00"), t("23:59"), 60, List.of(), false, t("08:00"));

        assertEquals(1, slots.size());
        assertEquals(t("23:00"), slots.get(0).endTime());
    }
}