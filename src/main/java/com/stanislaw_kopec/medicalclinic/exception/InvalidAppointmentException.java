package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class InvalidAppointmentException extends MedicalClinicException {

    public InvalidAppointmentException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
