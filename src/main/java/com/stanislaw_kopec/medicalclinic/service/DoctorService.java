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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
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
        return doctorMapper.toDTO(doctorRepository.save(doctor));
    }

    @Transactional
    public void assignFacility(Long doctorId, Long facilityId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new FacilityNotFoundException(facilityId));
        doctor.getFacilities().add(facility);
    }
}
