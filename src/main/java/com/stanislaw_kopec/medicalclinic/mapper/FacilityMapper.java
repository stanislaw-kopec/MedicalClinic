package com.stanislaw_kopec.medicalclinic.mapper;

import com.stanislaw_kopec.medicalclinic.dto.FacilityDTO;
import com.stanislaw_kopec.medicalclinic.model.Facility;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FacilityMapper {

    FacilityDTO toDTO(Facility facility);

    @Mapping(target = "id", ignore = true)
    Facility toFacility(FacilityDTO dto);
}
