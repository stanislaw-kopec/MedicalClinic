package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.dto.PatientDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.PatientService;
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
@RequestMapping("/patients")
public class PatientController {

    private final PatientService patientService;

    @Operation(summary = "List patients")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient page", useReturnTypeSchema = true, content = @Content(mediaType = "application/json"))
    })
    @GetMapping
    public PageDTO<PatientDTO> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(patientService.findAll(pageable));
    }

    @Operation(summary = "Get a patient by user email")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient found", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{email}")
    public PatientDTO get(@Parameter(description = "Patient user email", example = "jan@example.com") @PathVariable String email) {
        return patientService.get(email);
    }

    @Operation(summary = "Create a patient profile")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Patient created", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid patient data", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "User already has a patient profile", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientDTO create(@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Patient profile for an existing user", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PatientDTO.class),
                    examples = @ExampleObject(value = "{\"userId\":1,\"idCardNo\":\"ABC123456\",\"birthday\":\"1990-01-01\"}")))
            @Valid @RequestBody PatientDTO request) {
        return patientService.create(request);
    }

    @Operation(summary = "Delete a patient profile")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Patient deleted", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Patient is referenced by existing data", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @DeleteMapping("/{email}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Patient user email", example = "jan@example.com") @PathVariable String email) {
        patientService.delete(email);
    }

    @Operation(summary = "Update a patient profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient updated", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid patient data", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient or user not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "User already has a patient profile", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{email}")
    public PatientDTO update(
            @Parameter(description = "Patient user email", example = "jan@example.com") @PathVariable String email,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Complete patient profile data", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PatientDTO.class),
                    examples = @ExampleObject(value = "{\"userId\":1,\"idCardNo\":\"ABC123456\",\"birthday\":\"1990-01-01\"}")))
            @Valid @RequestBody PatientDTO request) {
        return patientService.edit(request, email);
    }

}
