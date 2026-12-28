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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:user-crud-jpa-test")
@AutoConfigureMockMvc
public class UserControllerJpaTest {

    private static final String USER_JSON = """
            {"email":"jan@example.com","password":"Password123","firstName":"Jan","lastName":"Kowalski","phoneNumber":"123456789"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    public void setup() {
        patientRepository.deleteAll();
        userRepository.deleteAll();
    }

    @AfterEach
    public void cleanup() {
        patientRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void create_DataCorrect_SavesUserWithoutCreatingPatient() throws Exception {
        //when and then
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("jan@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
        User stored = userRepository.findByEmail("jan@example.com").orElseThrow();
        Assertions.assertNotNull(stored.getId());
        Assertions.assertEquals("Password123", stored.getPassword());
        Assertions.assertEquals(0L, patientRepository.count());
    }

    @Test
    void getAndGetAll_UsersExist_ReturnStoredUsersWithoutPasswords() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));

        //when and then
        mockMvc.perform(get("/users/{id}", user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist());
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void update_UserHasPatient_ChangesAccountWithoutBreakingAssociation() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Patient patient = patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));
        String requestJson = USER_JSON.replace("jan@example.com", "new@example.com").replace("Kowalski", "Nowak");

        //when and then
        mockMvc.perform(put("/users/{id}", user.getId()).contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.lastName").value("Nowak"))
                .andExpect(jsonPath("$.password").doesNotExist());
        Assertions.assertTrue(userRepository.findByEmail("jan@example.com").isEmpty());
        Assertions.assertEquals(user.getId(), userRepository.findByEmail("new@example.com").orElseThrow().getId());
        Assertions.assertEquals(patient.getId(), patientRepository.findByUserEmail("new@example.com").orElseThrow().getId());
        Assertions.assertEquals(1L, patientRepository.count());
        mockMvc.perform(get("/patients/{email}", "new@example.com")).andExpect(status().isOk());
    }

    @Test
    void updatePassword_UserExists_ChangesOnlyAccountPassword() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Patient patient = patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        mockMvc.perform(patch("/users/{id}/password", user.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"NewPassword123\"}"))
                .andExpect(status().isNoContent());
        User updated = userRepository.findById(user.getId()).orElseThrow();
        Assertions.assertEquals("NewPassword123", updated.getPassword());
        Assertions.assertEquals("Jan", updated.getFirstName());
        Assertions.assertEquals(patient.getId(), patientRepository.findByUserId(user.getId()).orElseThrow().getId());
        mockMvc.perform(get("/users/{id}", user.getId())).andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void delete_UserWithoutPatient_DeletesAccount() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));

        //when and then
        mockMvc.perform(delete("/users/{id}", user.getId())).andExpect(status().isNoContent());
        Assertions.assertTrue(userRepository.findById(user.getId()).isEmpty());
    }

    @Test
    void delete_UserWithPatient_ReturnsConflictUntilProfileIsDeleted() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Patient patient = patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), user));

        //when and then
        mockMvc.perform(delete("/users/{id}", user.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot delete user with id " + user.getId() + " while a patient profile exists"));
        Assertions.assertTrue(userRepository.findById(user.getId()).isPresent());
        Assertions.assertTrue(patientRepository.findById(patient.getId()).isPresent());
        mockMvc.perform(delete("/patients/{email}", user.getEmail())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/users/{id}", user.getId())).andExpect(status().isNoContent());
        Assertions.assertEquals(0L, patientRepository.count());
        Assertions.assertEquals(0L, userRepository.count());
    }

    @Test
    void createAndUpdate_EmailInUse_ReturnConflictAndKeepBothAccounts() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        User other = userRepository.save(new User(null, "anna@example.com", "OtherPassword123", "Anna", "Nowak", "987654321"));

        //when and then
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USER_JSON)).andExpect(status().isConflict());
        mockMvc.perform(put("/users/{id}", other.getId()).contentType(MediaType.APPLICATION_JSON).content(USER_JSON)).andExpect(status().isConflict());
        Assertions.assertEquals(2L, userRepository.count());
        Assertions.assertEquals(user.getId(), userRepository.findByEmail("jan@example.com").orElseThrow().getId());
        Assertions.assertEquals(other.getId(), userRepository.findByEmail("anna@example.com").orElseThrow().getId());
    }
}
