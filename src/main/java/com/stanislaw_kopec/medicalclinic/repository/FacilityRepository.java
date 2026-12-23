package com.stanislaw_kopec.medicalclinic.repository;

import com.stanislaw_kopec.medicalclinic.model.Facility;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

    boolean existsByName(String name);
}
