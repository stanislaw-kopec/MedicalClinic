package com.stanislaw_kopec.medicalclinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Set;

public record DoctorDTO(
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) Long id,
        @NotNull @Positive Long userId,
        @NotBlank String specialization,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) Set<FacilityDTO> facilities) {
}
