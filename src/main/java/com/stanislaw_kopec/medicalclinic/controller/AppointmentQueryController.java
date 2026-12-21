package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.AppointmentService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AppointmentQueryController {

    private final AppointmentService appointmentService;

    @Operation(summary = "List future unreserved appointments for a doctor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Available appointments ordered by start time", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid doctor ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "Doctor not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/doctors/{doctorId}/appointments/available")
    public List<AppointmentDTO> getAvailable(@Parameter(description = "doctor ID", example = "1") @PathVariable Long doctorId) {
        return appointmentService.findAvailable(doctorId);
    }

    @Operation(summary = "List a patient's appointments, including past bookings")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient appointments ordered by start time", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid patient ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/patients/{patientId}/appointments")
    public List<AppointmentDTO> getByPatient(@Parameter(description = "patient ID", example = "1") @PathVariable Long patientId) {
        return appointmentService.findByPatient(patientId);
    }
}
