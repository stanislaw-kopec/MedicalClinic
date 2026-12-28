package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class AppointmentNotFoundException extends MedicalClinicException {

    public AppointmentNotFoundException(Long id) {
        super("Appointment with id " + id + " not found", HttpStatus.NOT_FOUND);
    }
}
