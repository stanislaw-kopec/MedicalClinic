package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AppointmentQueryController {

    private final AppointmentService appointmentService;

    @GetMapping("/doctors/{doctorId}/appointments/available")
    public List<AppointmentDTO> getAvailable(@PathVariable Long doctorId) {
        return appointmentService.findAvailable(doctorId);
    }

    @GetMapping("/patients/{patientId}/appointments")
    public List<AppointmentDTO> getByPatient(@PathVariable Long patientId) {
        return appointmentService.findByPatient(patientId);
    }
}
