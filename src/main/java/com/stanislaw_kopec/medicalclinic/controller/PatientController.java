package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.PatientDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/patients")
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    public PageDTO<PatientDTO> getAll(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(patientService.findAll(pageable));
    }

    @GetMapping("/{email}")
    public PatientDTO get(@PathVariable String email) {
        return patientService.get(email);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientDTO create(@Valid @RequestBody PatientDTO request) {
        return patientService.create(request);
    }

    @DeleteMapping("/{email}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String email) {
        patientService.delete(email);
    }

    @PutMapping("/{email}")
    public PatientDTO update(
            @PathVariable String email,
            @Valid @RequestBody PatientDTO request) {
        return patientService.edit(request, email);
    }

}
