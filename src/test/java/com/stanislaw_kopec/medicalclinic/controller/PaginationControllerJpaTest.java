package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.model.Appointment;
import com.stanislaw_kopec.medicalclinic.model.Doctor;
import com.stanislaw_kopec.medicalclinic.model.Facility;
import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.AppointmentRepository;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
import com.stanislaw_kopec.medicalclinic.repository.FacilityRepository;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import com.stanislaw_kopec.medicalclinic.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:pagination-jpa-test", "spring.jpa.open-in-view=false"})
@AutoConfigureMockMvc
public class PaginationControllerJpaTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private FacilityRepository facilityRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;

    private final List<User> users = new ArrayList<>();
    private final List<Patient> patients = new ArrayList<>();
    private final List<Doctor> doctors = new ArrayList<>();
    private final List<Facility> facilities = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();

    @BeforeEach
    public void setup() {
        cleanup();
        LocalDateTime start = LocalDate.now().plusDays(2).atTime(12, 0);
        for (int i = 0; i < 3; i++) {
            User user = userRepository.save(new User(null, "user" + i + "@example.com", "Password123", "Jan", "Nowak", "123456789"));
            Patient patient = patientRepository.save(new Patient(null, "ABC12345" + i, LocalDate.of(1990, 1, 1), user));
            Doctor doctor = doctorRepository.save(new Doctor(null, "Kardiologia", user, new HashSet<>()));
            Facility facility = facilityRepository.save(new Facility(null, "Clinic " + i, "Warszawa", "00-001", "Zdrowa", "12A"));
            Appointment appointment = appointmentRepository.save(new Appointment(null, start.plusHours(i), start.plusHours(i + 1), doctor, patient));
            users.add(user);
            patients.add(patient);
            doctors.add(doctor);
            facilities.add(facility);
            appointments.add(appointment);
        }
    }

    @AfterEach
    public void cleanup() {
        appointmentRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        facilityRepository.deleteAll();
        userRepository.deleteAll();
        users.clear();
        patients.clear();
        doctors.clear();
        facilities.clear();
        appointments.clear();
    }

    @Test
    void getAllUsers_SecondPageSortedDescending_ReturnsPageWithMetadataAndNoPassword() throws Exception {
        //when and then
        mockMvc.perform(get("/users").param("page", "1").param("size", "2").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(users.getFirst().getId()))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void getAllPatients_SecondPageSortedDescending_ReturnsPatientPage() throws Exception {
        //when and then
        mockMvc.perform(get("/patients").param("page", "1").param("size", "2").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(patients.getFirst().getId()))
                .andExpect(jsonPath("$.content[0].userId").value(users.getFirst().getId()))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void getAllDoctors_SecondPageSortedDescending_ReturnsDoctorPageWithFacilities() throws Exception {
        //given
        Doctor doctor = doctors.getFirst();
        doctor.getFacilities().add(facilities.getFirst());
        doctorRepository.save(doctor);

        //when and then
        mockMvc.perform(get("/doctors").param("page", "1").param("size", "2").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(doctor.getId()))
                .andExpect(jsonPath("$.content[0].facilities", hasSize(1)))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void getAllFacilities_SecondPageSortedByName_ReturnsFacilityPage() throws Exception {
        //when and then
        mockMvc.perform(get("/facilities").param("page", "1").param("size", "2").param("sort", "name,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Clinic 0"))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void getAllAppointments_SecondPageSortedByStartTime_ReturnsAppointmentPage() throws Exception {
        //when and then
        mockMvc.perform(get("/appointments").param("page", "1").param("size", "2").param("sort", "startTime,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(appointments.getFirst().getId()))
                .andExpect(jsonPath("$.content[0].doctorId").value(doctors.getFirst().getId()))
                .andExpect(jsonPath("$.content[0].patientId").value(patients.getFirst().getId()))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void getAll_NoPagingParameters_UsesFirstPageOfTwentyItems() throws Exception {
        //when and then
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].id").value(users.getFirst().getId()))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void getAll_PageBeyondLast_ReturnsEmptyContentAndKeepsTotalCount() throws Exception {
        //when and then
        mockMvc.perform(get("/users").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.pageNumber").value(5))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        Assertions.assertEquals(3L, userRepository.count());
    }

    @Test
    void getAll_NoUsers_ReturnsEmptyPage() throws Exception {
        //given
        cleanup();

        //when and then
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }
}
