package com.hams.dto.response;

import java.time.LocalDate;

import com.hams.entity.BlockedDate;

public record BlockedDateResponse(Long blockId, LocalDate blockedDate, String reason) {

    public static BlockedDateResponse from(BlockedDate blockedDate) {
        return new BlockedDateResponse(blockedDate.getId(), blockedDate.getBlockedDate(), blockedDate.getReason());
    }
}