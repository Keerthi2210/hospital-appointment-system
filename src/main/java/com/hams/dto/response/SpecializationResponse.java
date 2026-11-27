package com.hams.dto.response;

import com.hams.entity.Specialization;

public record SpecializationResponse(Long id, String name) {

    public static SpecializationResponse from(Specialization specialization) {
        return new SpecializationResponse(specialization.getId(), specialization.getName());
    }
}