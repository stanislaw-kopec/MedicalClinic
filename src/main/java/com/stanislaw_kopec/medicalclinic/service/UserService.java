package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.UserDTO;
import com.stanislaw_kopec.medicalclinic.dto.UpdatePasswordDTO;
import com.stanislaw_kopec.medicalclinic.exception.EmailAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.exception.UserHasPatientException;
import com.stanislaw_kopec.medicalclinic.exception.UserHasDoctorException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.mapper.UserMapper;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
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
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public Page<UserDTO> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(userMapper::toDTO);
    }

    public UserDTO get(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toDTO(user);
    }

    @Transactional
    public UserDTO create(UserDTO request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new EmailAlreadyInUseException("Email " + request.email() + " is already in use");
        }
        log.info("Creating user");
        UserDTO result = userMapper.toDTO(userRepository.save(userMapper.toUser(request)));
        log.info("Finished creating user {}", result.id());
        return result;
    }

    @Transactional
    public UserDTO edit(UserDTO request, Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        if (!user.getEmail().equals(request.email()) && userRepository.findByEmail(request.email()).isPresent()) {
            throw new EmailAlreadyInUseException("Email " + request.email() + " is already in use");
        }
        log.info("Updating user {}", id);
        user.setEmail(request.email());
        user.setPassword(request.password());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhoneNumber(request.phoneNumber());
        UserDTO result = userMapper.toDTO(userRepository.save(user));
        log.info("Finished updating user {}", id);
        return result;
    }

    @Transactional
    public void delete(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        if (patientRepository.existsByUserId(id)) {
            throw new UserHasPatientException(id);
        }
        if (doctorRepository.existsByUserId(id)) {
            throw new UserHasDoctorException(id);
        }
        log.info("Deleting user {}", id);
        userRepository.delete(user);
        log.info("Finished deleting user {}", id);
    }

    @Transactional
    public void updatePassword(Long id, UpdatePasswordDTO request) {
        User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        log.info("Updating password for user {}", id);
        user.setPassword(request.password());
        userRepository.save(user);
        log.info("Finished updating password for user {}", id);
    }
}
