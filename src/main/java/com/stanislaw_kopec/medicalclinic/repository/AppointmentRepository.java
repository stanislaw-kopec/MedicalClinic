package com.stanislaw_kopec.medicalclinic.repository;

import com.stanislaw_kopec.medicalclinic.model.Appointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findAllByOrderByStartTimeAsc();

    List<Appointment> findByDoctorIdAndPatientIsNullAndStartTimeAfterOrderByStartTimeAsc(Long doctorId, LocalDateTime now);

    List<Appointment> findByPatientIdOrderByStartTimeAsc(Long patientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.doctor.id = :doctorId and a.id <> :excludedId
            and a.startTime < :endTime and a.endTime > :startTime
            """)
    boolean overlapsDoctor(@Param("doctorId") Long doctorId, @Param("startTime") LocalDateTime startTime,
                           @Param("endTime") LocalDateTime endTime, @Param("excludedId") Long excludedId);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.patient.id = :patientId
            and a.startTime < :endTime and a.endTime > :startTime
            """)
    boolean overlapsPatient(@Param("patientId") Long patientId, @Param("startTime") LocalDateTime startTime,
                            @Param("endTime") LocalDateTime endTime);
}
