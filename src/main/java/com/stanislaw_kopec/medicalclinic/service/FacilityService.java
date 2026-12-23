package com.stanislaw_kopec.medicalclinic.service;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.exception.FacilityNameAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.mapper.FacilityMapper;
import com.stanislaw_kopec.medicalclinic.repository.FacilityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class FacilityService {

    private final FacilityRepository facilityRepository;
    private final FacilityMapper facilityMapper;

    public Page<FacilityDTO> findAll(Pageable pageable) {
        return facilityRepository.findAll(pageable).map(facilityMapper::toDTO);
    }

    @Transactional
    public FacilityDTO create(FacilityDTO request) {
        if (facilityRepository.existsByName(request.name())) {
            throw new FacilityNameAlreadyInUseException(request.name());
        }
        log.info("Creating facility");
        FacilityDTO result = facilityMapper.toDTO(facilityRepository.save(facilityMapper.toFacility(request)));
        log.info("Finished creating facility {}", result.id());
        return result;
    }
}
