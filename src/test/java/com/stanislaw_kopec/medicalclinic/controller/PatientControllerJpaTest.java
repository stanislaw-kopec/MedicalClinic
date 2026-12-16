package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import com.stanislaw_kopec.medicalclinic.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:patient-user-jpa-test")
@AutoConfigureMockMvc
public class PatientControllerJpaTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private UserRepository userRepository;

    private User user;

    @BeforeEach
    public void setup() {
        patientRepository.deleteAll();
        userRepository.deleteAll();
        user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
    }

    @AfterEach
    public void cleanup() {
        patientRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void create_ExistingUser_PersistsMandatoryUserAssociation() throws Exception {
        //given
        String requestJson = profileJson(user.getId());

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.password").doesNotExist());
        Patient stored = patientRepository.findByUserId(user.getId()).orElseThrow();
        Assertions.assertNotNull(stored.getId());
        Assertions.assertEquals("ABC123456", stored.getIdCardNo());
        Assertions.assertTrue(patientRepository.findByUserEmail(user.getEmail()).isPresent());
        Assertions.assertEquals(1L, userRepository.count());
    }

    @Test
    void create_UserNotFound_ReturnsNotFoundWithoutSavingPatient() throws Exception {
        //given
        Long missingId = user.getId() + 1000;

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(profileJson(missingId)))
                .andExpect(status().isNotFound());
        Assertions.assertEquals(0L, patientRepository.count());
    }

    @Test
    void create_UserAlreadyHasPatient_ReturnsConflict() throws Exception {
        //given
        patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(profileJson(user.getId())))
                .andExpect(status().isConflict());
        Assertions.assertEquals(1L, patientRepository.count());
    }

    @Test
    void save_SecondPatientForSameUser_DatabaseRejectsDuplicateAssociation() {
        //given
        patientRepository.saveAndFlush(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> patientRepository.saveAndFlush(new Patient(null, "OTHER123", LocalDate.of(1991, 2, 2), user)));
        Assertions.assertEquals(1L, patientRepository.count());
    }

    @Test
    void getAndGetAll_ProfileExists_ReturnStoredProfile() throws Exception {
        //given
        patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        mockMvc.perform(get("/patients/{email}", user.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.idCardNo").value("ABC123456"));
        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void update_SameUser_UpdatesProfileWithoutChangingAccount() throws Exception {
        //given
        Patient patient = patientRepository.save(new Patient(null, "OLD123456", LocalDate.of(1980, 2, 2), user));

        //when and then
        mockMvc.perform(put("/patients/{email}", user.getEmail()).contentType(MediaType.APPLICATION_JSON).content(profileJson(user.getId())))
                .andExpect(status().isOk());
        Patient updated = patientRepository.findById(patient.getId()).orElseThrow();
        Assertions.assertEquals("ABC123456", updated.getIdCardNo());
        Assertions.assertEquals(LocalDate.of(1990, 1, 1), updated.getBirthday());
        Assertions.assertEquals(1L, patientRepository.count());
        User unchanged = userRepository.findById(user.getId()).orElseThrow();
        Assertions.assertEquals("Password123", unchanged.getPassword());
        Assertions.assertEquals("Jan", unchanged.getFirstName());
    }

    @Test
    void update_FreeUser_ReassignsProfileAndPreservesPatientId() throws Exception {
        //given
        Patient patient = patientRepository.save(new Patient(null, "OLD123456", LocalDate.of(1980, 2, 2), user));
        User other = userRepository.save(new User(null, "anna@example.com", "OtherPassword123", "Anna", "Nowak", "987654321"));

        //when and then
        mockMvc.perform(put("/patients/{email}", user.getEmail()).contentType(MediaType.APPLICATION_JSON).content(profileJson(other.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(other.getId()));
        Assertions.assertEquals(patient.getId(), patientRepository.findByUserId(other.getId()).orElseThrow().getId());
        Assertions.assertTrue(patientRepository.findByUserId(user.getId()).isEmpty());
        Assertions.assertEquals(1L, patientRepository.count());
        Assertions.assertEquals(2L, userRepository.count());
    }

    @Test
    void update_UserAlreadyAssigned_ReturnsConflictWithoutChangingProfile() throws Exception {
        //given
        Patient patient = patientRepository.save(new Patient(null, "OLD123456", LocalDate.of(1980, 2, 2), user));
        User other = userRepository.save(new User(null, "anna@example.com", "OtherPassword123", "Anna", "Nowak", "987654321"));
        patientRepository.save(new Patient(null, "XYZ123456", LocalDate.of(1992, 2, 2), other));

        //when and then
        mockMvc.perform(put("/patients/{email}", user.getEmail()).contentType(MediaType.APPLICATION_JSON).content(profileJson(other.getId())))
                .andExpect(status().isConflict());
        Patient unchanged = patientRepository.findByUserId(user.getId()).orElseThrow();
        Assertions.assertEquals(patient.getId(), unchanged.getId());
        Assertions.assertEquals("OLD123456", unchanged.getIdCardNo());
        Assertions.assertEquals(2L, patientRepository.count());
    }

    @Test
    void delete_ProfileExists_DeletesPatientAndKeepsUser() throws Exception {
        //given
        patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        mockMvc.perform(delete("/patients/{email}", user.getEmail())).andExpect(status().isNoContent());
        Assertions.assertEquals(0L, patientRepository.count());
        Assertions.assertTrue(userRepository.findById(user.getId()).isPresent());
        mockMvc.perform(get("/patients/{email}", user.getEmail())).andExpect(status().isNotFound());
    }

    private String profileJson(Long userId) {
        return """
                {"userId":%d,"idCardNo":"ABC123456","birthday":"1990-01-01"}
                """.formatted(userId);
    }
}
