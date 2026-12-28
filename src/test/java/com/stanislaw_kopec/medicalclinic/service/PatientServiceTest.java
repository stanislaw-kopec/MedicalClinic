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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;

public class PatientServiceTest {

    private PatientRepository patientRepository;
    private UserRepository userRepository;
    private PatientService patientService;
    private User user;
    private Patient patient;

    @BeforeEach
    public void setup() {
        patientRepository = Mockito.mock(PatientRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        user = new User(1L, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789");
        patient = new Patient(10L, "ABC123456", LocalDate.of(1990, 1, 1), user);
        patientService = new PatientService(patientRepository, Mappers.getMapper(PatientMapper.class), userRepository);
    }

    @Test
    void get_PatientFound_ReturnsProfileWithUserId() {
        //given
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));

        //when
        PatientDTO result = patientService.get(user.getEmail());

        //then
        Assertions.assertEquals(new PatientDTO(10L, 1L, "ABC123456", LocalDate.of(1990, 1, 1)), result);
    }

    @Test
    void get_PatientNotFound_ThrowsNotFound() {
        //given
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.empty());

        //when and then
        PatientNotFoundException exception = Assertions.assertThrows(PatientNotFoundException.class, () -> patientService.get(user.getEmail()));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        Assertions.assertEquals("Patient with email " + user.getEmail() + " not found", exception.getMessage());
    }

    @Test
    void findAll_PatientsExist_ReturnsProfiles() {
        //given
        Pageable pageable = PageRequest.of(1, 1);
        when(patientRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(patient), pageable, 3));

        //when
        Page<PatientDTO> result = patientService.findAll(pageable);

        //then
        Assertions.assertAll(
                () -> Assertions.assertEquals(List.of(new PatientDTO(10L, 1L, "ABC123456", LocalDate.of(1990, 1, 1))), result.getContent()),
                () -> Assertions.assertEquals(1, result.getNumber()),
                () -> Assertions.assertEquals(1, result.getSize()),
                () -> Assertions.assertEquals(3L, result.getTotalElements())
        );
        Mockito.verify(patientRepository).findAll(pageable);
    }

    @Test
    void create_UserExists_PatientAssignedToUser() {
        //given
        PatientDTO request = new PatientDTO(null, 1L, "ABC123456", LocalDate.of(1990, 1, 1));
        Patient toSave = new Patient(null, request.idCardNo(), request.birthday(), user);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(patientRepository.save(toSave)).thenReturn(patient);

        //when and then
        Assertions.assertEquals(new PatientDTO(10L, request.userId(), request.idCardNo(), request.birthday()), patientService.create(request));
        Mockito.verify(patientRepository).save(toSave);
    }

    @Test
    void create_UserNotFound_ThrowsNotFound() {
        //given
        PatientDTO request = new PatientDTO(null, 1L, "ABC123456", LocalDate.of(1990, 1, 1));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> patientService.create(request));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        Assertions.assertEquals("User with id 1 not found", exception.getMessage());
    }

    @Test
    void create_UserAlreadyHasPatient_ThrowsConflict() {
        //given
        PatientDTO request = new PatientDTO(null, 1L, "ABC123456", LocalDate.of(1990, 1, 1));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(patientRepository.existsByUserId(1L)).thenReturn(true);

        //when and then
        UserAlreadyHasPatientException exception = Assertions.assertThrows(UserAlreadyHasPatientException.class, () -> patientService.create(request));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
    }

    @Test
    void edit_SameUser_UpdatesProfileAndPreservesId() {
        //given
        PatientDTO request = new PatientDTO(null, 1L, "NEW123456", LocalDate.of(1991, 2, 2));
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(patientRepository.save(patient)).thenReturn(patient);

        //when and then
        Assertions.assertEquals(new PatientDTO(10L, request.userId(), request.idCardNo(), request.birthday()), patientService.edit(request, user.getEmail()));
        Assertions.assertEquals(10L, patient.getId());
        Assertions.assertEquals("NEW123456", patient.getIdCardNo());
        Assertions.assertEquals("Password123", user.getPassword());
        Mockito.verify(patientRepository).save(patient);
    }

    @Test
    void edit_UnassignedUser_ReassignsProfile() {
        //given
        User other = new User(2L, "anna@example.com", "OtherPassword123", "Anna", "Nowak", "987654321");
        PatientDTO request = new PatientDTO(null, 2L, "NEW123456", LocalDate.of(1991, 2, 2));
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));
        when(patientRepository.existsByUserId(2L)).thenReturn(false);
        when(patientRepository.save(patient)).thenReturn(patient);

        //when and then
        Assertions.assertEquals(new PatientDTO(10L, request.userId(), request.idCardNo(), request.birthday()), patientService.edit(request, user.getEmail()));
        Assertions.assertSame(other, patient.getUser());
        Assertions.assertEquals(10L, patient.getId());
    }

    @Test
    void edit_UserAlreadyHasPatient_ThrowsConflict() {
        //given
        User other = new User(2L, "anna@example.com", "OtherPassword123", "Anna", "Nowak", "987654321");
        PatientDTO request = new PatientDTO(null, 2L, "NEW123456", LocalDate.of(1991, 2, 2));
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));
        when(patientRepository.existsByUserId(2L)).thenReturn(true);

        //when and then
        UserAlreadyHasPatientException exception = Assertions.assertThrows(UserAlreadyHasPatientException.class, () -> patientService.edit(request, user.getEmail()));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        Assertions.assertSame(user, patient.getUser());
        Assertions.assertEquals("ABC123456", patient.getIdCardNo());
    }

    @Test
    void edit_UserNotFound_ThrowsNotFound() {
        //given
        PatientDTO request = new PatientDTO(null, 2L, "NEW123456", LocalDate.of(1991, 2, 2));
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> patientService.edit(request, user.getEmail()));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        Assertions.assertEquals("ABC123456", patient.getIdCardNo());
    }

    @Test
    void edit_PatientNotFound_ThrowsNotFound() {
        //given
        PatientDTO request = new PatientDTO(null, 1L, "NEW123456", LocalDate.of(1991, 2, 2));
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.empty());

        //when and then
        PatientNotFoundException exception = Assertions.assertThrows(PatientNotFoundException.class, () -> patientService.edit(request, user.getEmail()));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void delete_PatientExists_DeletesOnlyProfile() {
        //given
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.of(patient));

        //when
        patientService.delete(user.getEmail());

        //then
        Mockito.verify(patientRepository).delete(patient);
    }

    @Test
    void delete_PatientNotFound_ThrowsNotFound() {
        //given
        when(patientRepository.findByUserEmail(user.getEmail())).thenReturn(Optional.empty());

        //when and then
        PatientNotFoundException exception = Assertions.assertThrows(PatientNotFoundException.class, () -> patientService.delete(user.getEmail()));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

}
