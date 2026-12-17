package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.service.FacilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    @GetMapping
    public PageDTO<FacilityDTO> getAll(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(facilityService.findAll(pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityDTO create(@Valid @RequestBody FacilityDTO request) {
        return facilityService.create(request);
    }
}
