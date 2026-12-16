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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<PatientDTO> findAll(Pageable pageable) {
        return patientRepository.findAll(pageable).map(patientMapper::toDTO);
    }

    @Transactional(readOnly = true)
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
        return patientMapper.toDTO(patientRepository.save(patient));
    }

    @Transactional
    public void delete(String email) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new PatientNotFoundException("Patient with email " + email + " not found"));
        patientRepository.delete(patient);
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
        patient.setUser(user);
        patient.setIdCardNo(request.idCardNo());
        patient.setBirthday(request.birthday());
        return patientMapper.toDTO(patientRepository.save(patient));
    }

}
