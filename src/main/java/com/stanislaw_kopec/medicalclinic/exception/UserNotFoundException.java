package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class UserNotFoundException extends MedicalClinicException {

    public UserNotFoundException(Long userId) {
        super("User with id " + userId + " not found", HttpStatus.NOT_FOUND);
    }
}
