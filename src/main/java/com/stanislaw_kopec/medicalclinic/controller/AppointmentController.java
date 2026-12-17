package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.AppointmentDTO;
import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.dto.AppointmentReservationDTO;
import com.stanislaw_kopec.medicalclinic.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    public PageDTO<AppointmentDTO> getAll(@PageableDefault(size = 20, sort = {"startTime", "id"}) Pageable pageable) {
        return PageDTO.from(appointmentService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public AppointmentDTO get(@PathVariable Long id) {
        return appointmentService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentDTO create(@Valid @RequestBody AppointmentDTO request) {
        return appointmentService.create(request);
    }

    @PutMapping("/{id}")
    public AppointmentDTO update(@PathVariable Long id, @Valid @RequestBody AppointmentDTO request) {
        return appointmentService.edit(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        appointmentService.delete(id);
    }

    @PatchMapping("/{id}/reservation")
    public AppointmentDTO reserve(@PathVariable Long id, @Valid @RequestBody AppointmentReservationDTO request) {
        return appointmentService.reserve(id, request);
    }
}
