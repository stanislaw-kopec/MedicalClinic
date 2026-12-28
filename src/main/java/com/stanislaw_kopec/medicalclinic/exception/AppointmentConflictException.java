package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class AppointmentConflictException extends MedicalClinicException {

    public AppointmentConflictException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
