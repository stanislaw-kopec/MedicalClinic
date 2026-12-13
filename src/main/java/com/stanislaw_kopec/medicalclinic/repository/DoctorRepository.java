package com.stanislaw_kopec.medicalclinic.repository;

import com.stanislaw_kopec.medicalclinic.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    boolean existsByUserId(Long userId);
}
