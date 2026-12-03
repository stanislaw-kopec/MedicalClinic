package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:patient-jpa-test")
@AutoConfigureMockMvc
public class PatientControllerJpaTest {

    private static final String PATIENT_JSON = """
            {
              "email": "jan@example.com",
              "password": "Password123",
              "idCardNo": "ABC123456",
              "firstName": "Jan",
              "lastName": "Kowalski",
              "phoneNumber": "123456789",
              "birthday": "1990-01-01"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PatientRepository patientRepository;

    @BeforeEach
    public void setup() {
        patientRepository.deleteAll();
    }

    @AfterEach
    public void cleanup() {
        patientRepository.deleteAll();
    }

    @Test
    void create_DataCorrect_PatientSavedInH2WithGeneratedId() throws Exception {
        //given
        String email = "jan@example.com";

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.password").doesNotExist());
        Patient created = patientRepository.findByEmail(email).orElseThrow();
        Assertions.assertNotNull(created.getId());
        Assertions.assertEquals("Password123", created.getPassword());
        Assertions.assertEquals(1L, patientRepository.count());
    }

    @Test
    void get_PatientWithEmailFound_ReturnsPatientFromH2() throws Exception {
        //given
        String email = "jan@example.com";
        patientRepository.save(new Patient(null, email, "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));

        //when and then
        mockMvc.perform(get("/patients/{email}", email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.firstName").value("Jan"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getAll_PatientsExist_ReturnsPatientsFromH2() throws Exception {
        //given
        patientRepository.save(new Patient(null, "jan@example.com", "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));

        //when and then
        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("jan@example.com"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void update_DataCorrect_PatientUpdatedInH2WithSameId() throws Exception {
        //given
        String email = "jan@example.com";
        String newEmail = "jan.nowy@example.com";
        Patient patient = patientRepository.save(new Patient(null, email, "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));
        Long id = patient.getId();
        String updatedJson = PATIENT_JSON.replace(email, newEmail).replace("Kowalski", "Nowak");

        //when and then
        mockMvc.perform(put("/patients/{email}", email).contentType(MediaType.APPLICATION_JSON).content(updatedJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(newEmail))
                .andExpect(jsonPath("$.lastName").value("Nowak"))
                .andExpect(jsonPath("$.password").doesNotExist());
        Patient updated = patientRepository.findByEmail(newEmail).orElseThrow();
        Assertions.assertEquals(id, updated.getId());
        Assertions.assertEquals("Nowak", updated.getLastName());
        Assertions.assertEquals(1L, patientRepository.count());
        Assertions.assertTrue(patientRepository.findByEmail(email).isEmpty());
    }

    @Test
    void updatePassword_DataCorrect_PasswordUpdatedInH2() throws Exception {
        //given
        String email = "jan@example.com";
        Patient patient = patientRepository.save(new Patient(null, email, "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));
        Long id = patient.getId();

        //when and then
        mockMvc.perform(patch("/patients/{email}/password", email).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"NewPassword123\"}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        Patient passwordUpdated = patientRepository.findByEmail(email).orElseThrow();
        Assertions.assertEquals("NewPassword123", passwordUpdated.getPassword());
        Assertions.assertEquals(id, passwordUpdated.getId());
        Assertions.assertEquals("Kowalski", passwordUpdated.getLastName());
        Assertions.assertEquals(1L, patientRepository.count());
    }

    @Test
    void delete_PatientWithEmailFound_PatientRemovedFromH2() throws Exception {
        //given
        String email = "jan@example.com";
        patientRepository.save(new Patient(null, email, "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));

        //when and then
        mockMvc.perform(delete("/patients/{email}", email))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        Assertions.assertTrue(patientRepository.findByEmail(email).isEmpty());
        Assertions.assertEquals(0L, patientRepository.count());
        mockMvc.perform(get("/patients/{email}", email))
                .andExpect(status().isNotFound());
    }

    @Test
    void createAndUpdate_EmailAlreadyInUse_ReturnConflictWithoutChangingRows() throws Exception {
        //given
        String email = "jan@example.com";
        Patient existing = patientRepository.save(new Patient(null, email, "Password123", "ABC123456", "Jan", "Kowalski", "123456789", LocalDate.of(1990, 1, 1)));
        Patient other = patientRepository.save(new Patient(null, "anna@example.com", "OtherPassword123", "XYZ123456", "Anna", "Nowak", "987654321", LocalDate.of(1992, 2, 2)));

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email " + email + " is already in use"));
        mockMvc.perform(put("/patients/{email}", other.getEmail()).contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isConflict());
        Assertions.assertEquals(2L, patientRepository.count());
        Assertions.assertEquals(existing.getId(), patientRepository.findByEmail(email).orElseThrow().getId());
        Patient unchanged = patientRepository.findById(other.getId()).orElseThrow();
        Assertions.assertEquals("anna@example.com", unchanged.getEmail());
        Assertions.assertEquals("Anna", unchanged.getFirstName());
        Assertions.assertEquals("OtherPassword123", unchanged.getPassword());
    }
}
