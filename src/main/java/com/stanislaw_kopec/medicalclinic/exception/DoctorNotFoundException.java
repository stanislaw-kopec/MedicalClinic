package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class DoctorNotFoundException extends MedicalClinicException {

    public DoctorNotFoundException(Long doctorId) {
        super("Doctor with id " + doctorId + " not found", HttpStatus.NOT_FOUND);
    }
}
