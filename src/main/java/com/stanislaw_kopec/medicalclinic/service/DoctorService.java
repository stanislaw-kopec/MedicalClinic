package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.DoctorDTO;
import com.stanislaw_kopec.medicalclinic.exception.DoctorNotFoundException;
import com.stanislaw_kopec.medicalclinic.exception.FacilityNotFoundException;
import com.stanislaw_kopec.medicalclinic.exception.UserAlreadyHasDoctorException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.mapper.DoctorMapper;
import com.stanislaw_kopec.medicalclinic.model.Doctor;
import com.stanislaw_kopec.medicalclinic.model.Facility;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
import com.stanislaw_kopec.medicalclinic.repository.FacilityRepository;
import com.stanislaw_kopec.medicalclinic.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorMapper doctorMapper;
    private final UserRepository userRepository;
    private final FacilityRepository facilityRepository;

    @Transactional(readOnly = true)
    public Page<DoctorDTO> findAll(Pageable pageable) {
        return doctorRepository.findAll(pageable).map(doctorMapper::toDTO);
    }

    @Transactional
    public DoctorDTO create(DoctorDTO request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));
        if (doctorRepository.existsByUserId(user.getId())) {
            throw new UserAlreadyHasDoctorException(user.getId());
        }
        Doctor doctor = doctorMapper.toDoctor(request);
        doctor.setUser(user);
        log.info("Creating doctor profile for user {}", user.getId());
        DoctorDTO result = doctorMapper.toDTO(doctorRepository.save(doctor));
        log.info("Finished creating doctor {}", result.id());
        return result;
    }

    @Transactional
    public void assignFacility(Long doctorId, Long facilityId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new FacilityNotFoundException(facilityId));
        log.info("Assigning facility {} to doctor {}", facilityId, doctorId);
        doctor.getFacilities().add(facility);
        log.info("Finished assigning facility {} to doctor {}", facilityId, doctorId);
    }
}
