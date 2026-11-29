package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.PatientDTO;
import com.stanislaw_kopec.medicalclinic.dto.UpdatePasswordDTO;
import com.stanislaw_kopec.medicalclinic.exception.EmailAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.exception.PatientNotFoundException;
import com.stanislaw_kopec.medicalclinic.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class PatientControllerTest {

    private static final String CREATE_REQUEST_JSON = """
            {
              "email": "jan123@fmail.com",
              "password": "Password1234",
              "idCardNo": "ABC777888",
              "firstName": "Jan",
              "lastName": "Kowalski",
              "phoneNumber": "222333444",
              "birthday": "2002-12-14"
            }
            """;

    @MockitoBean
    private PatientService patientService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void get_PatientWithEmailFound_ReturnsOkAndPatientJson() throws Exception {
        //given
        String email = "jan@wp.pl";
        PatientDTO patient = new PatientDTO(email, null, "CCS343434", "Jan", "Kowalski", "111222333", LocalDate.of(2000, 4, 21));
        when(patientService.get(email)).thenReturn(patient);

        //when and then
        mockMvc.perform(get("/patients/{email}", email).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.idCardNo").value("CCS343434"))
                .andExpect(jsonPath("$.firstName").value("Jan"))
                .andExpect(jsonPath("$.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("111222333"))
                .andExpect(jsonPath("$.birthday").value("2000-04-21"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(patientService).get(email);
    }

    @Test
    void get_PatientWithEmailNotFound_ReturnsNotFoundException() throws Exception {
        //given
        String email = "marek1234@gmail.com";
        String message = "Patient with email " + email + " not found";
        when(patientService.get(email)).thenThrow(new PatientNotFoundException(message));

        //when and then
        mockMvc.perform(get("/patients/{email}", email).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).get(email);
    }

    @Test
    void getAll_DataCorrect_ReturnsOkAndPatientJson() throws Exception {
        //given
        List<PatientDTO> patients = List.of(
            new PatientDTO("jan@wp.pl", null, "CCS343434", "Jan", "Kowalski", "111222333", LocalDate.of(2000, 4, 21)),
            new PatientDTO("anna@gmail.com", null, "NDS111444", "Anna", "Wanna", "987987987", LocalDate.of(2002, 12, 14)));
        when(patientService.findAll()).thenReturn(patients);

        //when and then
        mockMvc.perform(get("/patients").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].email").value("jan@wp.pl"))
                .andExpect(jsonPath("$[0].idCardNo").value("CCS343434"))
                .andExpect(jsonPath("$[0].firstName").value("Jan"))
                .andExpect(jsonPath("$[0].lastName").value("Kowalski"))
                .andExpect(jsonPath("$[0].phoneNumber").value("111222333"))
                .andExpect(jsonPath("$[0].birthday").value("2000-04-21"))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[1].email").value("anna@gmail.com"))
                .andExpect(jsonPath("$[1].idCardNo").value("NDS111444"))
                .andExpect(jsonPath("$[1].firstName").value("Anna"))
                .andExpect(jsonPath("$[1].lastName").value("Wanna"))
                .andExpect(jsonPath("$[1].phoneNumber").value("987987987"))
                .andExpect(jsonPath("$[1].birthday").value("2002-12-14"))
                .andExpect(jsonPath("$[1].password").doesNotExist());
        verify(patientService).findAll();
    }

    @Test
    void getAll_NoData_ReturnsBlankList() throws Exception {
        //given
        List<PatientDTO> patients = List.of();
        when(patientService.findAll()).thenReturn(patients);

        //when and then
        mockMvc.perform(get("/patients").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));
        verify(patientService).findAll();
    }

    @Test
    void create_DataCorrect_ReturnsCreatedAndPatientJson() throws Exception {
        //given
        PatientDTO patient = new PatientDTO("jan123@fmail.com", "Password1234", "ABC777888", "Jan", "Kowalski", "222333444", LocalDate.of(2002, 12, 14));
        when(patientService.create(patient)).thenReturn(patient);

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(CREATE_REQUEST_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.email").value("jan123@fmail.com"))
                .andExpect(jsonPath("$.idCardNo").value("ABC777888"))
                .andExpect(jsonPath("$.firstName").value("Jan"))
                .andExpect(jsonPath("$.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("222333444"))
                .andExpect(jsonPath("$.birthday").value("2002-12-14"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(patientService).create(patient);
    }

    @Test
    void create_EmailAlreadyInUse_ReturnsConflictAndErrorMessage() throws Exception {
        //given
        PatientDTO request = new PatientDTO("jan123@fmail.com", "Password1234", "ABC777888", "Jan", "Kowalski", "222333444", LocalDate.of(2002, 12, 14));
        String message = "Email " + request.email() + " is already in use";
        when(patientService.create(request)).thenThrow(new EmailAlreadyInUseException(message));

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(CREATE_REQUEST_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).create(request);
    }

    @Test
    void delete_PatientWithEmailFound_ReturnsNoContent() throws Exception {
        //given
        String email = "jan@wp.pl";

        //when and then
        mockMvc.perform(delete("/patients/{email}", email))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(patientService).delete(email);
    }

    @Test
    void delete_PatientWithEmailNotFound_ReturnsNotFoundAndErrorMessage() throws Exception {
        //given
        String email = "marek1234@gmail.com";
        String message = "Patient with email " + email + " not found";
        doThrow(new PatientNotFoundException(message)).when(patientService).delete(email);

        //when and then
        mockMvc.perform(delete("/patients/{email}", email).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).delete(email);
    }

    @Test
    void update_DataCorrect_ReturnsCreatedAndPatientJson() throws Exception {
        //given
        String email = "jan@wp.pl";
        PatientDTO request = new PatientDTO("jan123@fmail.com", "Password1234", "ABC777888", "Jan", "Kowalski", "222333444", LocalDate.of(2002, 12, 14));
        when(patientService.edit(request, email)).thenReturn(request);

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(CREATE_REQUEST_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.email").value("jan123@fmail.com"))
                .andExpect(jsonPath("$.idCardNo").value("ABC777888"))
                .andExpect(jsonPath("$.firstName").value("Jan"))
                .andExpect(jsonPath("$.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("222333444"))
                .andExpect(jsonPath("$.birthday").value("2002-12-14"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(patientService).edit(request, email);
    }

    @Test
    void update_PatientWithEmailNotFound_ReturnsNotFoundAndErrorMessage() throws Exception {
        //given
        String email = "jan@wp.pl";
        PatientDTO request = new PatientDTO("jan123@fmail.com", "Password1234", "ABC777888", "Jan", "Kowalski", "222333444", LocalDate.of(2002, 12, 14));
        String message = "Patient with email " + email + " not found";
        when(patientService.edit(request, email)).thenThrow(new PatientNotFoundException(message));

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(CREATE_REQUEST_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).edit(request, email);
    }

    @Test
    void update_EmailAlreadyInUse_ReturnsConflictAndErrorMessage() throws Exception {
        //given
        String email = "jan@wp.pl";
        PatientDTO request = new PatientDTO("jan123@fmail.com", "Password1234", "ABC777888", "Jan", "Kowalski", "222333444", LocalDate.of(2002, 12, 14));
        String message = "Email " + request.email() + " is already in use";
        when(patientService.edit(request, email)).thenThrow(new EmailAlreadyInUseException(message));

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(CREATE_REQUEST_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).edit(request, email);
    }

    @Test
    void update_BlankEmail_ReturnsBadRequest() throws Exception {
        //given
        String email = "jan@wp.pl";
        String requestJson = CREATE_REQUEST_JSON.replace("jan123@fmail.com", " ");

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatePassword_DataCorrect_ReturnsNoContent() throws Exception {
        //given
        String email = "jan@wp.pl";
        UpdatePasswordDTO request = new UpdatePasswordDTO("NewSecret123");
        String requestJson = """
                {"password": "NewSecret123"}
                """;

        //when and then
        mockMvc.perform(patch("/patients/{email}/password", email).contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(patientService).updatePassword(email, request);
    }

    @Test
    void updatePassword_PatientWithEmailNotFound_ReturnsNotFoundAndErrorMessage() throws Exception {
        //given
        String email = "jan@wp.pl";
        UpdatePasswordDTO request = new UpdatePasswordDTO("NewSecret123");
        String message = "Patient with email " + email + " not found";
        String requestJson = """
                {"password": "NewSecret123"}
                """;
        doThrow(new PatientNotFoundException(message)).when(patientService).updatePassword(email, request);

        //when and then
        mockMvc.perform(patch("/patients/{email}/password", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(message));
        verify(patientService).updatePassword(email, request);
    }

    @Test
    void updatePassword_BlankPassword_ReturnsBadRequest() throws Exception {
        //given
        String email = "jan@wp.pl";
        String requestJson = """
                {"password": " "}
                """;

        //when and then
        mockMvc.perform(patch("/patients/{email}/password", email).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_BlankEmail_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = CREATE_REQUEST_JSON.replace("jan123@fmail.com", " ");

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
    }
}
