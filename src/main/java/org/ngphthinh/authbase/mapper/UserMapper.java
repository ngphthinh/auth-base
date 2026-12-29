package org.ngphthinh.authbase.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.ngphthinh.authbase.dto.request.RegisterRequest;
import org.ngphthinh.authbase.dto.response.RegisterResponse;
import org.ngphthinh.authbase.dto.response.CurrentUserResponse;
import org.ngphthinh.authbase.enums.RoleName;
import org.ngphthinh.authbase.entity.User;

import java.util.UUID;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "email", source = "normalizedEmail")
    @Mapping(target = "password", source = "encodedPassword")
    @Mapping(target = "fullName", source = "normalizedFullName")
    @Mapping(target = "role", source = "role")
    @Mapping(target = "createdAt", ignore = true)
    User toUser(RegisterRequest request, String normalizedEmail, String normalizedFullName,
                String encodedPassword, UUID id, RoleName role);

    RegisterResponse toRegisterResponse(User user);

    CurrentUserResponse toCurrentUserResponse(User user);
}
