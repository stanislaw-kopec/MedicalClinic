package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.PatientDTO;
import com.stanislaw_kopec.medicalclinic.exception.PatientNotFoundException;
import com.stanislaw_kopec.medicalclinic.exception.UserAlreadyHasPatientException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class PatientControllerTest {

    private final Pageable pageable = PageRequest.of(0, 20, Sort.by("id"));

    private static final String PROFILE_JSON = """
            {"userId":1,"idCardNo":"ABC123456","birthday":"1990-01-01"}
            """;
    private final String email = "jan@example.com";
    private final PatientDTO profile = new PatientDTO(null, 1L, "ABC123456", LocalDate.of(1990, 1, 1));

    @MockitoBean
    private PatientService patientService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void get_PatientFound_ReturnsProfile() throws Exception {
        //given
        when(patientService.get(email)).thenReturn(profile);

        //when and then
        mockMvc.perform(get("/patients/{email}", email).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.idCardNo").value("ABC123456"))
                .andExpect(jsonPath("$.birthday").value("1990-01-01"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(patientService).get(email);
    }

    @Test
    void get_PatientNotFound_ReturnsNotFound() throws Exception {
        //given
        String message = "Patient with email " + email + " not found";
        when(patientService.get(email)).thenThrow(new PatientNotFoundException(message));

        //when and then
        mockMvc.perform(get("/patients/{email}", email)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void getAll_ProfilesExist_ReturnsProfiles() throws Exception {
        //given
        when(patientService.findAll(pageable)).thenReturn(new PageImpl<>(List.of(profile), pageable, 1));

        //when and then
        mockMvc.perform(get("/patients")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1))).andExpect(jsonPath("$.content[0].userId").value(1));
    }

    @Test
    void getAll_NoProfiles_ReturnsEmptyList() throws Exception {
        //given
        when(patientService.findAll(pageable)).thenReturn(Page.empty(pageable));

        //when and then
        mockMvc.perform(get("/patients")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        verify(patientService).findAll(pageable);
    }

    @Test
    void create_UserExists_ReturnsCreated() throws Exception {
        //given
        when(patientService.create(profile)).thenReturn(profile);

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(1));
        verify(patientService).create(profile);
    }

    @Test
    void create_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        when(patientService.create(profile)).thenThrow(new UserNotFoundException(1L));

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void create_UserAlreadyHasPatient_ReturnsConflict() throws Exception {
        //given
        when(patientService.create(profile)).thenThrow(new UserAlreadyHasPatientException(1L));

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("User with id 1 already has a patient profile"));
    }

    @Test
    void create_MissingUserId_ReturnsBadRequest() throws Exception {
        //given
        String invalidJson = PROFILE_JSON.replace("\"userId\":1", "\"userId\":null");

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(invalidJson)).andExpect(status().isBadRequest());
    }

    @Test
    void update_DataCorrect_ReturnsUpdatedProfile() throws Exception {
        //given
        when(patientService.edit(profile, email)).thenReturn(profile);

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(1)).andExpect(jsonPath("$.idCardNo").value("ABC123456"));
        verify(patientService).edit(profile, email);
    }

    @Test
    void update_PatientNotFound_ReturnsNotFound() throws Exception {
        //given
        when(patientService.edit(profile, email)).thenThrow(new PatientNotFoundException("Patient not found"));

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Patient not found"));
    }

    @Test
    void update_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        when(patientService.edit(profile, email)).thenThrow(new UserNotFoundException(1L));

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void update_UserAlreadyHasPatient_ReturnsConflict() throws Exception {
        //given
        when(patientService.edit(profile, email)).thenThrow(new UserAlreadyHasPatientException(1L));

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("User with id 1 already has a patient profile"));
    }

    @Test
    void update_InvalidBirthday_ReturnsBadRequest() throws Exception {
        //given
        String invalidJson = PROFILE_JSON.replace("\"1990-01-01\"", "null");

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(invalidJson)).andExpect(status().isBadRequest());
    }

    @Test
    void delete_PatientExists_ReturnsNoContent() throws Exception {
        //given
        //when and then
        mockMvc.perform(delete("/patients/{email}", email)).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(patientService).delete(email);
    }

    @Test
    void delete_PatientNotFound_ReturnsNotFound() throws Exception {
        //given
        doThrow(new PatientNotFoundException("Patient not found")).when(patientService).delete(email);

        //when and then
        mockMvc.perform(delete("/patients/{email}", email)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Patient not found"));
    }

}
