package com.stanislaw_kopec.medicalclinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record FacilityDTO(
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) Long id,
        @NotBlank String name,
        @NotBlank String city,
        @NotBlank String postalCode,
        @NotBlank String street,
        @NotBlank String buildingNumber) {
}
