package com.stanislaw_kopec.medicalclinic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AppointmentReservationDTO(@NotNull @Positive Long patientId) {
}
