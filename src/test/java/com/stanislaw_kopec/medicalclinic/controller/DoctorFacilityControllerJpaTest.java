package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.model.Doctor;
import com.stanislaw_kopec.medicalclinic.model.Facility;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
import com.stanislaw_kopec.medicalclinic.repository.FacilityRepository;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashSet;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:doctor-facility-jpa-test", "spring.jpa.open-in-view=false"})
@AutoConfigureMockMvc
public class DoctorFacilityControllerJpaTest {

    private static final String FACILITY_JSON = """
            {"name":"Centrum Zdrowia","city":"Warszawa","postalCode":"00-001","street":"Zdrowa","buildingNumber":"12A"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private FacilityRepository facilityRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void setup() {
        doctorRepository.deleteAll();
        facilityRepository.deleteAll();
        userRepository.deleteAll();
    }

    @AfterEach
    public void cleanup() {
        doctorRepository.deleteAll();
        facilityRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void createFacility_DataCorrect_SavesFacility() throws Exception {
        //when and then
        mockMvc.perform(post("/facilities").contentType(MediaType.APPLICATION_JSON).content(FACILITY_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Centrum Zdrowia"))
                .andExpect(jsonPath("$.city").value("Warszawa"))
                .andExpect(jsonPath("$.postalCode").value("00-001"))
                .andExpect(jsonPath("$.street").value("Zdrowa"))
                .andExpect(jsonPath("$.buildingNumber").value("12A"));
        Assertions.assertTrue(facilityRepository.existsByName("Centrum Zdrowia"));
    }

    @Test
    void createFacility_NameInUse_ReturnsConflict() throws Exception {
        //given
        facilityRepository.save(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));

        //when and then
        mockMvc.perform(post("/facilities").contentType(MediaType.APPLICATION_JSON).content(FACILITY_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Facility name Centrum Zdrowia is already in use"));
        Assertions.assertEquals(1L, facilityRepository.count());
    }

    @Test
    void createFacility_BlankName_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = FACILITY_JSON.replace("Centrum Zdrowia", "");

        //when and then
        mockMvc.perform(post("/facilities").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
        Assertions.assertEquals(0L, facilityRepository.count());
    }

    @Test
    void saveFacility_NameInUse_DatabaseRejectsDuplicate() {
        //given
        facilityRepository.saveAndFlush(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));
        Facility duplicate = new Facility(null, "Centrum Zdrowia", "Krakow", "30-001", "Nowa", "3");

        //when and then
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> facilityRepository.saveAndFlush(duplicate));
        Assertions.assertEquals(1L, facilityRepository.count());
    }

    @Test
    void getAllFacilities_FacilityExists_ReturnsStoredFacility() throws Exception {
        //given
        Facility facility = facilityRepository.save(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));

        //when and then
        mockMvc.perform(get("/facilities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(facility.getId()))
                .andExpect(jsonPath("$.content[0].name").value("Centrum Zdrowia"));
    }

    @Test
    void createDoctor_UserExists_SavesDoctorWithEmptyFacilities() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        String requestJson = "{\"userId\":" + user.getId() + ",\"specialization\":\"Kardiologia\"}";

        //when and then
        mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.specialization").value("Kardiologia"))
                .andExpect(jsonPath("$.facilities", hasSize(0)))
                .andExpect(jsonPath("$.password").doesNotExist());
        Assertions.assertTrue(doctorRepository.existsByUserId(user.getId()));
        Assertions.assertEquals(1L, userRepository.count());
    }

    @Test
    void createDoctor_UserNotFound_ReturnsNotFound() throws Exception {
        //when and then
        mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content("{\"userId\":999999,\"specialization\":\"Kardiologia\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User with id 999999 not found"));
        Assertions.assertEquals(0L, doctorRepository.count());
    }

    @Test
    void createDoctor_UserAlreadyHasDoctor_ReturnsConflict() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));
        String requestJson = "{\"userId\":" + user.getId() + ",\"specialization\":\"Neurologia\"}";

        //when and then
        mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("User with id " + user.getId() + " already has a doctor profile"));
        Assertions.assertEquals(1L, doctorRepository.count());
    }

    @Test
    void createDoctor_BlankSpecialization_ReturnsBadRequest() throws Exception {
        //when and then
        mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content("{\"userId\":1,\"specialization\":\"\"}"))
                .andExpect(status().isBadRequest());
        Assertions.assertEquals(0L, doctorRepository.count());
    }

    @Test
    void getAllDoctors_DoctorExists_ReturnsProfileWithoutAccountPassword() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Doctor doctor = doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));

        //when and then
        mockMvc.perform(get("/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(doctor.getId()))
                .andExpect(jsonPath("$.content[0].userId").value(user.getId()))
                .andExpect(jsonPath("$.content[0].specialization").value("Kardiologia"))
                .andExpect(jsonPath("$.content[0].facilities", hasSize(0)))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void assignFacility_TwoDoctorsAndTwoFacilities_PersistsManyToManyRelationship() throws Exception {
        //given
        User firstUser = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        User secondUser = userRepository.save(new User(null, "anna@example.com", "Password123", "Anna", "Nowak", "987654321"));
        Doctor firstDoctor = doctorRepository.save(new Doctor(null, "Kardiologia", firstUser, new HashSet<>()));
        Doctor secondDoctor = doctorRepository.save(new Doctor(null, "Neurologia", secondUser, new HashSet<>()));
        Facility firstFacility = facilityRepository.save(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));
        Facility secondFacility = facilityRepository.save(new Facility(null, "Poradnia", "Krakow", "30-001", "Nowa", "3"));

        //when and then
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", firstDoctor.getId(), firstFacility.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", firstDoctor.getId(), secondFacility.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", secondDoctor.getId(), firstFacility.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", secondDoctor.getId(), secondFacility.getId()))
                .andExpect(status().isNoContent());
        Assertions.assertEquals(4L, jdbcTemplate.queryForObject("select count(*) from doctor_facilities", Long.class));
        mockMvc.perform(get("/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].facilities", hasSize(2)))
                .andExpect(jsonPath("$.content[1].facilities", hasSize(2)));
        Assertions.assertEquals(2L, facilityRepository.count());
        Assertions.assertEquals(2L, doctorRepository.count());
    }

    @Test
    void assignFacility_AlreadyAssigned_DoesNotDuplicateRelationship() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Doctor doctor = doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));
        Facility facility = facilityRepository.save(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));

        //when and then
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", doctor.getId(), facility.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", doctor.getId(), facility.getId()))
                .andExpect(status().isNoContent());
        Assertions.assertEquals(1L, jdbcTemplate.queryForObject("select count(*) from doctor_facilities", Long.class));
    }

    @Test
    void assignFacility_DoctorNotFound_ReturnsNotFound() throws Exception {
        //given
        Facility facility = facilityRepository.save(new Facility(null, "Centrum Zdrowia", "Warszawa", "00-001", "Zdrowa", "12A"));

        //when and then
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", 999999, facility.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Doctor with id 999999 not found"));
        Assertions.assertEquals(0L, jdbcTemplate.queryForObject("select count(*) from doctor_facilities", Long.class));
    }

    @Test
    void assignFacility_FacilityNotFound_ReturnsNotFound() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        Doctor doctor = doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));

        //when and then
        mockMvc.perform(put("/doctors/{doctorId}/facilities/{facilityId}", doctor.getId(), 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Facility with id 999999 not found"));
        Assertions.assertEquals(0L, jdbcTemplate.queryForObject("select count(*) from doctor_facilities", Long.class));
    }

    @Test
    void deleteUser_DoctorExists_ReturnsConflictAndKeepsProfile() throws Exception {
        //given
        User user = userRepository.save(new User(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789"));
        doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));

        //when and then
        mockMvc.perform(delete("/users/{id}", user.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot delete user with id " + user.getId() + " while a doctor profile exists"));
        Assertions.assertTrue(userRepository.existsById(user.getId()));
        Assertions.assertTrue(doctorRepository.existsByUserId(user.getId()));
    }
}
