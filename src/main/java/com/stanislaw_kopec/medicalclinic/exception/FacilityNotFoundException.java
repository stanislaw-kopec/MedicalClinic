package com.stanislaw_kopec.medicalclinic.exception;

import org.springframework.http.HttpStatus;

public class FacilityNotFoundException extends MedicalClinicException {

    public FacilityNotFoundException(Long facilityId) {
        super("Facility with id " + facilityId + " not found", HttpStatus.NOT_FOUND);
    }
}
