package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class UserHasDoctorException extends MedicalClinicException {

    public UserHasDoctorException(Long userId) {
        super("Cannot delete user with id " + userId + " while a doctor profile exists", HttpStatus.CONFLICT);
    }
}
