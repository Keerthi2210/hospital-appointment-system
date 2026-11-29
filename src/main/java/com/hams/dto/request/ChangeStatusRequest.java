package com.hams.dto.request;

import com.hams.entity.AccountStatus;

import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(

        @NotNull(message = "Status is required")
        AccountStatus status
) {
}