package com.stanislaw_kopec.medicalclinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record AppointmentDTO(
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) Long id,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @NotNull @Positive Long doctorId,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) Long patientId) {
}
