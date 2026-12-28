package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class UserHasPatientException extends MedicalClinicException {

    public UserHasPatientException(Long userId) {
        super("Cannot delete user with id " + userId + " while a patient profile exists", HttpStatus.CONFLICT);
    }
}
