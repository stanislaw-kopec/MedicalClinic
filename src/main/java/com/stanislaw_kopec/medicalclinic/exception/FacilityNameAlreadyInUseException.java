package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class FacilityNameAlreadyInUseException extends MedicalClinicException {

    public FacilityNameAlreadyInUseException(String name) {
        super("Facility name " + name + " is already in use", HttpStatus.CONFLICT);
    }
}
