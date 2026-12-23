package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.dto.AppointmentReservationDTO;
import com.stanislaw_kopec.medicalclinic.exception.MedicalClinicException;
import com.stanislaw_kopec.medicalclinic.model.Appointment;
import com.stanislaw_kopec.medicalclinic.model.Doctor;
import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.model.User;
import com.stanislaw_kopec.medicalclinic.repository.AppointmentRepository;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import com.stanislaw_kopec.medicalclinic.repository.UserRepository;
import com.stanislaw_kopec.medicalclinic.service.AppointmentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-jpa-test", "spring.jpa.open-in-view=false"})
@AutoConfigureMockMvc
public class AppointmentControllerJpaTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 2, 12, 0);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AppointmentService appointmentService;
    @MockitoBean
    private Clock clock;

    private Doctor doctor;
    private Doctor otherDoctor;
    private Patient patient;
    private Patient otherPatient;

    @BeforeEach
    public void setup() {
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();
        when(clock.instant()).thenReturn(Instant.parse("2030-01-01T08:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneId.of("Europe/Warsaw"));
        User doctorUser = userRepository.save(new User(null, "doctor@example.com", "Password123", "Jan", "Nowak", "123456789"));
        User otherDoctorUser = userRepository.save(new User(null, "otherdoctor@example.com", "Password123", "Anna", "Nowak", "123456789"));
        User patientUser = userRepository.save(new User(null, "patient@example.com", "Password123", "Marta", "Kowalska", "123456789"));
        User otherPatientUser = userRepository.save(new User(null, "otherpatient@example.com", "Password123", "Adam", "Kowalski", "123456789"));
        doctor = doctorRepository.save(new Doctor(null, "Kardiologia", doctorUser, new HashSet<>()));
        otherDoctor = doctorRepository.save(new Doctor(null, "Neurologia", otherDoctorUser, new HashSet<>()));
        patient = patientRepository.save(new Patient(null, "ABC123456", LocalDate.of(1990, 1, 1), patientUser));
        otherPatient = patientRepository.save(new Patient(null, "DEF123456", LocalDate.of(1991, 1, 1), otherPatientUser));
    }

    @AfterEach
    public void cleanup() {
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void create_DataCorrect_SavesAvailableAppointmentAndIgnoresPatientId() throws Exception {
        //given
        String requestJson = appointmentJson(doctor.getId(), START, START.plusHours(1))
                .replace("}", ",\"patientId\":" + patient.getId() + "}");

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.doctorId").value(doctor.getId()))
                .andExpect(jsonPath("$.startTime").value("2030-01-02T12:00:00"))
                .andExpect(jsonPath("$.endTime").value("2030-01-02T13:00:00"))
                .andExpect(jsonPath("$.patientId").isEmpty());
        Assertions.assertEquals(1L, appointmentRepository.count());
        Assertions.assertNull(appointmentRepository.findAll().getFirst().getPatient());
    }

    @Test
    void create_StartTimeInPast_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = appointmentJson(doctor.getId(), START.minusYears(1), START.minusYears(1).plusHours(1));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Appointment must start in the future"));
        Assertions.assertEquals(0L, appointmentRepository.count());
    }

    @Test
    void create_EndNotAfterStart_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = appointmentJson(doctor.getId(), START, START);

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("End time must be after start time"));
    }

    @Test
    void create_StartOutsideQuarterHour_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = appointmentJson(doctor.getId(), START.plusMinutes(5), START.plusHours(1));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_EndWithSeconds_ReturnsBadRequest() throws Exception {
        //given
        String requestJson = appointmentJson(doctor.getId(), START, START.plusHours(1).plusSeconds(1));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_RequiredFieldsMissing_ReturnsBadRequest() throws Exception {
        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_DoctorNotFound_ReturnsNotFound() throws Exception {
        //given
        String requestJson = appointmentJson(999999L, START, START.plusHours(1));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_OverlapsExistingAppointment_ReturnsConflict() throws Exception {
        //given
        appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        String requestJson = appointmentJson(doctor.getId(), START.plusMinutes(30), START.plusHours(2));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Doctor already has an appointment at this time"));
        Assertions.assertEquals(1L, appointmentRepository.count());
    }

    @Test
    void create_AdjacentSlotAndSameTimeForOtherDoctor_AreAllowed() throws Exception {
        //given
        appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(appointmentJson(doctor.getId(), START.plusHours(1), START.plusHours(2))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(appointmentJson(otherDoctor.getId(), START, START.plusHours(1))))
                .andExpect(status().isCreated());
        Assertions.assertEquals(3L, appointmentRepository.count());
    }

    @Test
    void getAndGetAll_AppointmentsExist_ReturnStoredAppointments() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));

        //when and then
        mockMvc.perform(get("/appointments/{id}", appointment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(patient.getId()));
        mockMvc.perform(get("/appointments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void update_AvailableAppointment_ChangesTimeAndDoctor() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        String requestJson = appointmentJson(otherDoctor.getId(), START.plusDays(1), START.plusDays(1).plusMinutes(30));

        //when and then
        mockMvc.perform(put("/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointment.getId()))
                .andExpect(jsonPath("$.doctorId").value(otherDoctor.getId()));
        Assertions.assertEquals(START.plusDays(1), appointmentRepository.findById(appointment.getId()).orElseThrow().getStartTime());
    }

    @Test
    void update_UnchangedTime_DoesNotConflictWithItself() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(put("/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(appointmentJson(doctor.getId(), START, START.plusHours(1))))
                .andExpect(status().isOk());
    }

    @Test
    void update_ReservedAppointment_ReturnsConflictAndKeepsTime() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));

        //when and then
        mockMvc.perform(put("/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(appointmentJson(doctor.getId(), START.plusDays(1), START.plusDays(1).plusHours(1))))
                .andExpect(status().isConflict());
        Assertions.assertEquals(START, appointmentRepository.findById(appointment.getId()).orElseThrow().getStartTime());
    }

    @Test
    void update_OverlapsOtherAppointment_ReturnsConflictAndKeepsOriginalTime() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        appointmentRepository.save(new Appointment(null, START.plusHours(2), START.plusHours(3), doctor, null));
        String requestJson = appointmentJson(doctor.getId(), START.plusHours(2).plusMinutes(15), START.plusHours(4));

        //when and then
        mockMvc.perform(put("/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isConflict());
        Assertions.assertEquals(START, appointmentRepository.findById(appointment.getId()).orElseThrow().getStartTime());
    }

    @Test
    void update_NewTimeInPast_ReturnsBadRequestAndKeepsOriginalTime() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        String requestJson = appointmentJson(doctor.getId(), START.minusYears(1), START.minusYears(1).plusHours(1));

        //when and then
        mockMvc.perform(put("/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isBadRequest());
        Assertions.assertEquals(START, appointmentRepository.findById(appointment.getId()).orElseThrow().getStartTime());
    }

    @Test
    void delete_ReservedAppointment_DeletesOnlyAppointment() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));

        //when and then
        mockMvc.perform(delete("/appointments/{id}", appointment.getId())).andExpect(status().isNoContent());
        Assertions.assertFalse(appointmentRepository.existsById(appointment.getId()));
        Assertions.assertTrue(doctorRepository.existsById(doctor.getId()));
        Assertions.assertTrue(patientRepository.existsById(patient.getId()));
    }

    @Test
    void reserve_AvailableAppointment_AssignsPatient() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":" + patient.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(patient.getId()));
        Assertions.assertEquals(1, appointmentRepository.findByPatientIdOrderByStartTimeAsc(patient.getId()).size());
    }

    @Test
    void reserve_AlreadyReserved_ReturnsConflict() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":" + otherPatient.getId() + "}"))
                .andExpect(status().isConflict());
        Assertions.assertEquals(0, appointmentRepository.findByPatientIdOrderByStartTimeAsc(otherPatient.getId()).size());
    }

    @Test
    void reserve_AppointmentAlreadyStarted_ReturnsConflict() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START.minusYears(1), START.minusYears(1).plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":" + patient.getId() + "}"))
                .andExpect(status().isConflict());
        Assertions.assertNull(appointmentRepository.findById(appointment.getId()).orElseThrow().getPatient());
    }

    @Test
    void reserve_PatientHasOverlappingAppointment_ReturnsConflict() throws Exception {
        //given
        appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));
        Appointment appointment = appointmentRepository.save(new Appointment(null, START.plusMinutes(30), START.plusHours(2), otherDoctor, null));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":" + patient.getId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void reserve_PatientNotFound_ReturnsNotFound() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void reserve_PatientIdMissing_ReturnsBadRequest() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(patch("/appointments/{id}/reservation", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void appointmentNotFound_OperationsReturnNotFound() throws Exception {
        //when and then
        mockMvc.perform(get("/appointments/999999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/appointments/999999")).andExpect(status().isNotFound());
        mockMvc.perform(put("/appointments/999999").contentType(MediaType.APPLICATION_JSON).content(appointmentJson(doctor.getId(), START, START.plusHours(1))))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/appointments/999999/reservation").contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":" + patient.getId() + "}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAvailable_MixedAppointments_ReturnsOnlyFutureFreeSlotsOfSelectedDoctor() throws Exception {
        //given
        Appointment available = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        appointmentRepository.save(new Appointment(null, START.plusDays(1), START.plusDays(1).plusHours(1), doctor, patient));
        appointmentRepository.save(new Appointment(null, START.minusYears(1), START.minusYears(1).plusHours(1), doctor, null));
        appointmentRepository.save(new Appointment(null, START, START.plusHours(1), otherDoctor, null));

        //when and then
        mockMvc.perform(get("/doctors/{doctorId}/appointments/available", doctor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(available.getId()));
    }

    @Test
    void getByPatient_MixedAppointments_ReturnsOnlyPatientsBookingsIncludingPastOnes() throws Exception {
        //given
        appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, patient));
        appointmentRepository.save(new Appointment(null, START.minusYears(1), START.minusYears(1).plusHours(1), doctor, patient));
        appointmentRepository.save(new Appointment(null, START.plusDays(1), START.plusDays(1).plusHours(1), doctor, otherPatient));
        appointmentRepository.save(new Appointment(null, START.plusDays(2), START.plusDays(2).plusHours(1), doctor, null));

        //when and then
        mockMvc.perform(get("/patients/{patientId}/appointments", patient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].patientId").value(patient.getId()))
                .andExpect(jsonPath("$[1].patientId").value(patient.getId()));
    }

    @Test
    void getAppointments_DoctorOrPatientNotFound_ReturnsNotFound() throws Exception {
        //when and then
        mockMvc.perform(get("/doctors/999999/appointments/available")).andExpect(status().isNotFound());
        mockMvc.perform(get("/patients/999999/appointments")).andExpect(status().isNotFound());
    }

    @Test
    void reserve_TwoPatientsCompeteForOneSlot_OnlyOneSucceeds() throws Exception {
        //given
        Appointment appointment = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));

        //when
        List<HttpStatus> results = runConcurrently(
                () -> appointmentService.reserve(appointment.getId(), new AppointmentReservationDTO(patient.getId())),
                () -> appointmentService.reserve(appointment.getId(), new AppointmentReservationDTO(otherPatient.getId())));

        //then
        Assertions.assertTrue(results.contains(HttpStatus.OK));
        Assertions.assertTrue(results.contains(HttpStatus.CONFLICT));
        Assertions.assertEquals(1L, appointmentRepository.count());
    }

    @Test
    void reserve_OnePatientCompetesForOverlappingSlots_OnlyOneSucceeds() throws Exception {
        //given
        Appointment first = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), doctor, null));
        Appointment second = appointmentRepository.save(new Appointment(null, START, START.plusHours(1), otherDoctor, null));

        //when
        List<HttpStatus> results = runConcurrently(
                () -> appointmentService.reserve(first.getId(), new AppointmentReservationDTO(patient.getId())),
                () -> appointmentService.reserve(second.getId(), new AppointmentReservationDTO(patient.getId())));

        //then
        Assertions.assertTrue(results.contains(HttpStatus.OK));
        Assertions.assertTrue(results.contains(HttpStatus.CONFLICT));
        Assertions.assertEquals(1, appointmentRepository.findByPatientIdOrderByStartTimeAsc(patient.getId()).size());
    }

    @Test
    void create_ConcurrentOverlappingSlotsForOneDoctor_OnlyOneSucceeds() throws Exception {
        //given
        AppointmentDTO first = new AppointmentDTO(null, START, START.plusHours(1), doctor.getId(), null);
        AppointmentDTO second = new AppointmentDTO(null, START.plusMinutes(30), START.plusHours(2), doctor.getId(), null);

        //when
        List<HttpStatus> results = runConcurrently(() -> appointmentService.create(first), () -> appointmentService.create(second));

        //then
        Assertions.assertTrue(results.contains(HttpStatus.OK));
        Assertions.assertTrue(results.contains(HttpStatus.CONFLICT));
        Assertions.assertEquals(1L, appointmentRepository.count());
    }

    private String appointmentJson(Long doctorId, LocalDateTime startTime, LocalDateTime endTime) {
        return "{\"doctorId\":" + doctorId + ",\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\"}";
    }

    private List<HttpStatus> runConcurrently(Callable<AppointmentDTO> first, Callable<AppointmentDTO> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstResult = executor.submit(() -> executeAfterStart(first, ready, start));
            var secondResult = executor.submit(() -> executeAfterStart(second, ready, start));
            Assertions.assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            return List.of(firstResult.get(15, TimeUnit.SECONDS), secondResult.get(15, TimeUnit.SECONDS));
        }
    }

    private HttpStatus executeAfterStart(Callable<AppointmentDTO> action, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent test did not start");
        }
        try {
            action.call();
            return HttpStatus.OK;
        } catch (MedicalClinicException exception) {
            return exception.getHttpStatus();
        }
    }
}
