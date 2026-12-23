package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.UpdatePasswordDTO;
import com.stanislaw_kopec.medicalclinic.dto.UserDTO;
import com.stanislaw_kopec.medicalclinic.exception.EmailAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.exception.UserHasPatientException;
import com.stanislaw_kopec.medicalclinic.exception.UserHasDoctorException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.mapper.UserMapper;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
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

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;

public class UserServiceTest {

    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private UserRepository userRepository;
    private UserService userService;
    private User user;

    @BeforeEach
    public void setup() {
        patientRepository = Mockito.mock(PatientRepository.class);
        doctorRepository = Mockito.mock(DoctorRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        user = new User(1L, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789");
        userService = new UserService(userRepository, Mappers.getMapper(UserMapper.class), patientRepository, doctorRepository);
    }

    @Test
    void get_UserFound_ReturnsUserWithoutPassword() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        //when
        UserDTO result = userService.get(1L);

        //then
        Assertions.assertEquals(new UserDTO(1L, "jan@example.com", null, "Jan", "Kowalski", "123456789"), result);
    }

    @Test
    void get_UserNotFound_ThrowsNotFound() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> userService.get(1L));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        Assertions.assertEquals("User with id 1 not found", exception.getMessage());
    }

    @Test
    void findAll_UsersExist_ReturnsUsersWithoutPasswords() {
        //given
        Pageable pageable = PageRequest.of(1, 1);
        when(userRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(user), pageable, 3));

        //when
        Page<UserDTO> result = userService.findAll(pageable);

        //then
        Assertions.assertAll(
                () -> Assertions.assertEquals(List.of(new UserDTO(1L, user.getEmail(), null, "Jan", "Kowalski", "123456789")), result.getContent()),
                () -> Assertions.assertEquals(1, result.getNumber()),
                () -> Assertions.assertEquals(1, result.getSize()),
                () -> Assertions.assertEquals(3L, result.getTotalElements())
        );
        Mockito.verify(userRepository).findAll(pageable);
    }

    @Test
    void create_DataCorrect_SavesPasswordButExcludesItFromResponse() {
        //given
        UserDTO request = new UserDTO(null, user.getEmail(), "Password123", "Jan", "Kowalski", "123456789");
        User toSave = new User(null, user.getEmail(), "Password123", "Jan", "Kowalski", "123456789");
        when(userRepository.save(toSave)).thenReturn(user);

        //when
        UserDTO result = userService.create(request);

        //then
        Assertions.assertNull(result.password());
        Assertions.assertEquals(1L, result.id());
        Mockito.verify(userRepository).save(toSave);
    }

    @Test
    void create_EmailInUse_ThrowsConflict() {
        //given
        UserDTO request = new UserDTO(null, user.getEmail(), "Password123", "Jan", "Kowalski", "123456789");
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        //when and then
        EmailAlreadyInUseException exception = Assertions.assertThrows(EmailAlreadyInUseException.class, () -> userService.create(request));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        Assertions.assertEquals("Email " + user.getEmail() + " is already in use", exception.getMessage());
    }

    @Test
    void edit_SameEmail_UpdatesUserAndPreservesId() {
        //given
        UserDTO request = new UserDTO(null, user.getEmail(), "NewPassword123", "Jan", "Nowak", "987654321");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        //when
        UserDTO result = userService.edit(request, 1L);

        //then
        Assertions.assertEquals(1L, result.id());
        Assertions.assertEquals("Nowak", result.lastName());
        Assertions.assertEquals("987654321", result.phoneNumber());
        Assertions.assertNull(result.password());
        Assertions.assertEquals("NewPassword123", user.getPassword());
        Mockito.verify(userRepository).save(user);
    }

    @Test
    void edit_NewEmailAvailable_UpdatesEmail() {
        //given
        UserDTO request = new UserDTO(null, "new@example.com", "NewPassword123", "Jan", "Nowak", "123456789");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());
        when(userRepository.save(user)).thenReturn(user);

        //when and then
        Assertions.assertEquals(request.email(), userService.edit(request, 1L).email());
        Assertions.assertEquals(1L, user.getId());
    }

    @Test
    void edit_NewEmailInUse_ThrowsConflict() {
        //given
        UserDTO request = new UserDTO(null, "anna@example.com", "Password123", "Jan", "Nowak", "123456789");
        User other = new User(2L, request.email(), "OtherPassword123", "Anna", "Nowak", "987654321");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(other));

        //when and then
        EmailAlreadyInUseException exception = Assertions.assertThrows(EmailAlreadyInUseException.class, () -> userService.edit(request, 1L));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        Assertions.assertEquals("jan@example.com", user.getEmail());
    }

    @Test
    void edit_UserNotFound_ThrowsNotFound() {
        //given
        UserDTO request = new UserDTO(null, user.getEmail(), "Password123", "Jan", "Nowak", "123456789");
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> userService.edit(request, 1L));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void delete_UserWithoutPatient_DeletesUser() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        //when
        userService.delete(1L);

        //then
        Mockito.verify(userRepository).delete(user);
    }

    @Test
    void delete_UserWithPatient_ThrowsConflict() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(patientRepository.existsByUserId(1L)).thenReturn(true);

        //when and then
        UserHasPatientException exception = Assertions.assertThrows(UserHasPatientException.class, () -> userService.delete(1L));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
    }

    @Test
    void delete_UserNotFound_ThrowsNotFound() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> userService.delete(1L));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void delete_UserWithDoctor_ThrowsConflict() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(doctorRepository.existsByUserId(1L)).thenReturn(true);

        //when and then
        UserHasDoctorException exception = Assertions.assertThrows(UserHasDoctorException.class, () -> userService.delete(1L));
        Assertions.assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        Mockito.verify(userRepository, Mockito.never()).delete(user);
    }

    @Test
    void updatePassword_UserExists_UpdatesPassword() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        //when
        userService.updatePassword(1L, new UpdatePasswordDTO("NewPassword123"));

        //then
        Assertions.assertEquals("NewPassword123", user.getPassword());
        Assertions.assertEquals(1L, user.getId());
        Mockito.verify(userRepository).save(user);
    }

    @Test
    void updatePassword_UserNotFound_ThrowsNotFound() {
        //given
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        //when and then
        UserNotFoundException exception = Assertions.assertThrows(UserNotFoundException.class, () -> userService.updatePassword(1L, new UpdatePasswordDTO("NewPassword123")));
        Assertions.assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

}
