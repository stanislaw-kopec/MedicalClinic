package com.stanislaw_kopec.medicalclinic.mapper;

import com.stanislaw_kopec.medicalclinic.dto.DoctorDTO;
import com.stanislaw_kopec.medicalclinic.model.Doctor;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", uses = FacilityMapper.class, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DoctorMapper {

    @Mapping(target = "userId", source = "user.id")
    DoctorDTO toDTO(Doctor doctor);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "facilities", ignore = true)
    Doctor toDoctor(DoctorDTO dto);
}
