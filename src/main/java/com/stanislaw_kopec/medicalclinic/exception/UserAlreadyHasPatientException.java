package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyHasPatientException extends MedicalClinicException {

    public UserAlreadyHasPatientException(Long userId) {
        super("User with id " + userId + " already has a patient profile", HttpStatus.CONFLICT);
    }
}
