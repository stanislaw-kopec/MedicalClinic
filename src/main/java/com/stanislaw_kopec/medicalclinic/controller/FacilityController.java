package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.service.FacilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    @GetMapping
    public List<FacilityDTO> getAll() {
        return facilityService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityDTO create(@Valid @RequestBody FacilityDTO request) {
        return facilityService.create(request);
    }
}
