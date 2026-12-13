package com.stanislaw_kopec.medicalclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record PatientDTO(
        @NotNull @Positive Long userId,
        @NotBlank String idCardNo,
        @NotNull @PastOrPresent LocalDate birthday) {
}
