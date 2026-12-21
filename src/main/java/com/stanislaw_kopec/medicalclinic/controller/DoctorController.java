package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.DoctorDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.DoctorService;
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
@RequestMapping("/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    @Operation(summary = "List doctors with their facilities")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor page", useReturnTypeSchema = true, content = @Content(mediaType = "application/json"))
    })
    @GetMapping
    public PageDTO<DoctorDTO> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(doctorService.findAll(pageable));
    }

    @Operation(summary = "Create a doctor profile")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Doctor created", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid doctor data", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "User already has a doctor profile", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorDTO create(@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Doctor profile for an existing user; facilities are assigned separately", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = DoctorDTO.class),
                    examples = @ExampleObject(value = "{\"userId\":1,\"specialization\":\"Cardiology\"}")))
            @Valid @RequestBody DoctorDTO request) {
        return doctorService.create(request);
    }

    @Operation(summary = "Assign a facility to a doctor")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Facility assigned; repeated assignment has no effect", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid doctor or facility ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "Doctor or facility not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{doctorId}/facilities/{facilityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignFacility(@Parameter(description = "doctor ID", example = "1") @PathVariable Long doctorId, @Parameter(description = "facility ID", example = "1") @PathVariable Long facilityId) {
        doctorService.assignFacility(doctorId, facilityId);
    }
}
