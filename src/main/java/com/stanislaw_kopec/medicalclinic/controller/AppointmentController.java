package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.dto.AppointmentReservationDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.AppointmentService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @Operation(summary = "List appointments")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment page", useReturnTypeSchema = true, content = @Content(mediaType = "application/json"))
    })
    @GetMapping
    public PageDTO<AppointmentDTO> getAll(@ParameterObject @PageableDefault(size = 20, sort = {"startTime", "id"}) Pageable pageable) {
        return PageDTO.from(appointmentService.findAll(pageable));
    }

    @Operation(summary = "Get an appointment by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment found", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid appointment ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "Appointment not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}")
    public AppointmentDTO get(@Parameter(description = "appointment ID", example = "1") @PathVariable Long id) {
        return appointmentService.get(id);
    }

    @Operation(summary = "Create an available appointment")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Appointment created", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid appointment data or time range", content = @Content),
            @ApiResponse(responseCode = "404", description = "Doctor not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Doctor already has an overlapping appointment", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentDTO create(@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Future time slot for an existing doctor. Times must fall on a full quarter hour; endTime must be after startTime. Adjust the example dates before sending.", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AppointmentDTO.class),
                    examples = @ExampleObject(value = "{\"startTime\":\"2030-01-15T10:00:00\",\"endTime\":\"2030-01-15T10:30:00\",\"doctorId\":1}")))
            @Valid @RequestBody AppointmentDTO request) {
        return appointmentService.create(request);
    }

    @Operation(summary = "Update an unreserved appointment")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment updated", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid appointment ID, data or time range", content = @Content),
            @ApiResponse(responseCode = "404", description = "Appointment or doctor not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Appointment is reserved or doctor has an overlapping appointment", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{id}")
    public AppointmentDTO update(@Parameter(description = "appointment ID", example = "1") @PathVariable Long id, @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "New doctor and future time slot for an unreserved appointment. Times must fall on a full quarter hour; endTime must be after startTime. Adjust the example dates before sending.", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AppointmentDTO.class),
                    examples = @ExampleObject(value = "{\"startTime\":\"2030-01-15T11:00:00\",\"endTime\":\"2030-01-15T11:30:00\",\"doctorId\":1}")))
            @Valid @RequestBody AppointmentDTO request) {
        return appointmentService.edit(id, request);
    }

    @Operation(summary = "Delete an appointment")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Appointment deleted", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid appointment ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "Appointment not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "appointment ID", example = "1") @PathVariable Long id) {
        appointmentService.delete(id);
    }

    @Operation(summary = "Reserve an appointment for a patient")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment reserved", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid appointment ID or patient data", content = @Content),
            @ApiResponse(responseCode = "404", description = "Appointment or patient not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Appointment is reserved, already started or overlaps another patient booking", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PatchMapping("/{id}/reservation")
    public AppointmentDTO reserve(@Parameter(description = "appointment ID", example = "1") @PathVariable Long id, @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Existing patient to reserve the appointment for", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AppointmentReservationDTO.class),
                    examples = @ExampleObject(value = "{\"patientId\":1}")))
            @Valid @RequestBody AppointmentReservationDTO request) {
        return appointmentService.reserve(id, request);
    }
}
