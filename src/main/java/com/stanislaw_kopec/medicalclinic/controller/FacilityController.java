package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.FacilityService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    @Operation(summary = "List facilities")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facility page", useReturnTypeSchema = true, content = @Content(mediaType = "application/json"))
    })
    @GetMapping
    public PageDTO<FacilityDTO> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(facilityService.findAll(pageable));
    }

    @Operation(summary = "Create a facility")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Facility created", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid facility data", content = @Content),
            @ApiResponse(responseCode = "409", description = "Facility name already in use", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityDTO create(@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Facility to create", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = FacilityDTO.class),
                    examples = @ExampleObject(value = "{\"name\":\"Medical Clinic\",\"city\":\"Krakow\",\"postalCode\":\"30-001\",\"street\":\"Zdrowa\",\"buildingNumber\":\"12A\"}")))
            @Valid @RequestBody FacilityDTO request) {
        return facilityService.create(request);
    }
}
