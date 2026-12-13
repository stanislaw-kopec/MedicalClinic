package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.exception.FacilityNameAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.mapper.FacilityMapper;
import com.stanislaw_kopec.medicalclinic.repository.FacilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FacilityService {

    private final FacilityRepository facilityRepository;
    private final FacilityMapper facilityMapper;

    @Transactional(readOnly = true)
    public List<FacilityDTO> findAll() {
        return facilityRepository.findAll().stream().map(facilityMapper::toDTO).toList();
    }

    @Transactional
    public FacilityDTO create(FacilityDTO request) {
        if (facilityRepository.existsByName(request.name())) {
            throw new FacilityNameAlreadyInUseException(request.name());
        }
        return facilityMapper.toDTO(facilityRepository.save(facilityMapper.toFacility(request)));
    }
}
