package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.dto.AppointmentReservationDTO;
import com.stanislaw_kopec.medicalclinic.exception.*;
import com.stanislaw_kopec.medicalclinic.mapper.AppointmentMapper;
import com.stanislaw_kopec.medicalclinic.model.Appointment;
import com.stanislaw_kopec.medicalclinic.model.Doctor;
import com.stanislaw_kopec.medicalclinic.model.Patient;
import com.stanislaw_kopec.medicalclinic.repository.AppointmentRepository;
import com.stanislaw_kopec.medicalclinic.repository.DoctorRepository;
import com.stanislaw_kopec.medicalclinic.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentMapper appointmentMapper;
    private final Clock clock;

    public Page<AppointmentDTO> findAll(Pageable pageable) {
        return appointmentRepository.findAll(pageable).map(appointmentMapper::toDTO);
    }

    public AppointmentDTO get(Long id) {
        return appointmentMapper.toDTO(appointmentRepository.findById(id)
                .orElseThrow(() -> new AppointmentNotFoundException(id)));
    }

    @Transactional
    public AppointmentDTO create(AppointmentDTO request) {
        Doctor doctor = doctorRepository.findByIdForUpdate(request.doctorId())
                .orElseThrow(() -> new DoctorNotFoundException(request.doctorId()));
        validateTime(request.startTime(), request.endTime());
        validateDoctorAvailability(doctor.getId(), request.startTime(), request.endTime(), 0L);
        Appointment appointment = appointmentMapper.toAppointment(request);
        appointment.setDoctor(doctor);
        log.info("Creating appointment for doctor {}", doctor.getId());
        AppointmentDTO result = appointmentMapper.toDTO(appointmentRepository.save(appointment));
        log.info("Finished creating appointment {}", result.id());
        return result;
    }

    @Transactional
    public AppointmentDTO edit(Long id, AppointmentDTO request) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppointmentNotFoundException(id));
        if (appointment.getPatient() != null) {
            throw new AppointmentConflictException("Cannot edit a reserved appointment");
        }
        Doctor doctor = doctorRepository.findByIdForUpdate(request.doctorId())
                .orElseThrow(() -> new DoctorNotFoundException(request.doctorId()));
        validateTime(request.startTime(), request.endTime());
        validateDoctorAvailability(doctor.getId(), request.startTime(), request.endTime(), id);
        log.info("Updating appointment {}", id);
        appointment.setStartTime(request.startTime());
        appointment.setEndTime(request.endTime());
        appointment.setDoctor(doctor);
        AppointmentDTO result = appointmentMapper.toDTO(appointment);
        log.info("Finished updating appointment {}", id);
        return result;
    }

    @Transactional
    public void delete(Long id) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppointmentNotFoundException(id));
        log.info("Deleting appointment {}", id);
        appointmentRepository.delete(appointment);
        log.info("Finished deleting appointment {}", id);
    }

    @Transactional
    public AppointmentDTO reserve(Long id, AppointmentReservationDTO request) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppointmentNotFoundException(id));
        if (appointment.getPatient() != null) {
            throw new AppointmentConflictException("Appointment is already reserved");
        }
        Patient patient = patientRepository.findByIdForUpdate(request.patientId())
                .orElseThrow(() -> new PatientNotFoundException("Patient with id " + request.patientId() + " not found"));
        if (!appointment.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new AppointmentConflictException("Cannot reserve a past or already started appointment");
        }
        if (appointmentRepository.overlapsPatient(patient.getId(), appointment.getStartTime(), appointment.getEndTime())) {
            throw new AppointmentConflictException("Patient already has an appointment at this time");
        }
        log.info("Reserving appointment {} for patient {}", id, patient.getId());
        appointment.setPatient(patient);
        AppointmentDTO result = appointmentMapper.toDTO(appointment);
        log.info("Finished reserving appointment {} for patient {}", id, patient.getId());
        return result;
    }

    public List<AppointmentDTO> findAvailable(Long doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new DoctorNotFoundException(doctorId);
        }
        return appointmentRepository.findByDoctorIdAndPatientIsNullAndStartTimeAfterOrderByStartTimeAsc(doctorId, LocalDateTime.now(clock))
                .stream().map(appointmentMapper::toDTO).toList();
    }

    public List<AppointmentDTO> findByPatient(Long patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new PatientNotFoundException("Patient with id " + patientId + " not found");
        }
        return appointmentRepository.findByPatientIdOrderByStartTimeAsc(patientId).stream().map(appointmentMapper::toDTO).toList();
    }

    private void validateTime(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            throw new InvalidAppointmentException("Start time and end time are required");
        }
        if (!startTime.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidAppointmentException("Appointment must start in the future");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidAppointmentException("End time must be after start time");
        }
        if (!isQuarterHour(startTime) || !isQuarterHour(endTime)) {
            throw new InvalidAppointmentException("Start time and end time must be on a full quarter hour");
        }
    }

    private boolean isQuarterHour(LocalDateTime time) {
        return time.getMinute() % 15 == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }

    private void validateDoctorAvailability(Long doctorId, LocalDateTime startTime, LocalDateTime endTime, Long excludedId) {
        if (appointmentRepository.overlapsDoctor(doctorId, startTime, endTime, excludedId)) {
            throw new AppointmentConflictException("Doctor already has an appointment at this time");
        }
    }
}
