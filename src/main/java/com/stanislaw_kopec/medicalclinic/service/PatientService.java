package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.PatientDTO;
import com.stanislaw_kopec.medicalclinic.exception.PatientNotFoundException;
import com.stanislaw_kopec.medicalclinic.exception.UserAlreadyHasPatientException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.mapper.PatientMapper;
import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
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
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final UserRepository userRepository;

    public Page<PatientDTO> findAll(Pageable pageable) {
        return patientRepository.findAll(pageable).map(patientMapper::toDTO);
    }

    public PatientDTO get(String email) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient with email " + email + " not found"));
        return patientMapper.toDTO(patient);
    }

    @Transactional
    public PatientDTO create(PatientDTO request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));
        if (patientRepository.existsByUserId(user.getId())) {
            throw new UserAlreadyHasPatientException(user.getId());
        }
        Patient patient = patientMapper.toPatient(request);
        patient.setUser(user);
        log.info("Creating patient profile for user {}", user.getId());
        PatientDTO result = patientMapper.toDTO(patientRepository.save(patient));
        log.info("Finished creating patient {}", result.id());
        return result;
    }

    @Transactional
    public void delete(String email) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient with email " + email + " not found"));
        log.info("Deleting patient {}", patient.getId());
        patientRepository.delete(patient);
        log.info("Finished deleting patient {}", patient.getId());
    }

    @Transactional
    public PatientDTO edit(PatientDTO request, String email) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient with email " + email + " not found"));
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));
        if (!patient.getUser().getId().equals(user.getId()) && patientRepository.existsByUserId(user.getId())) {
            throw new UserAlreadyHasPatientException(user.getId());
        }
        log.info("Updating patient {}", patient.getId());
        patient.setUser(user);
        patient.setIdCardNo(request.idCardNo());
        patient.setBirthday(request.birthday());
        PatientDTO result = patientMapper.toDTO(patientRepository.save(patient));
        log.info("Finished updating patient {}", patient.getId());
        return result;
    }

}
