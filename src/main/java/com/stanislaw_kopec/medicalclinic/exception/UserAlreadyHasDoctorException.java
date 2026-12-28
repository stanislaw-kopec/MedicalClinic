package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyHasDoctorException extends MedicalClinicException {

    public UserAlreadyHasDoctorException(Long userId) {
        super("User with id " + userId + " already has a doctor profile", HttpStatus.CONFLICT);
    }
}
