package com.stanislaw_kopec.medicalclinic.mapper;

import com.stanislaw_kopec.medicalclinic.dto.UserDTO;
import com.stanislaw_kopec.medicalclinic.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    @Mapping(target = "password", ignore = true)
    UserDTO toDTO(User user);

    @Mapping(target = "id", ignore = true)
    User toUser(UserDTO dto);
}
