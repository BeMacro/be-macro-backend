package com.bemacro.organization.presentation.mapper;

import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.presentation.dto.CreateUserRequest;
import com.bemacro.organization.presentation.dto.UpdateUserRequest;
import com.bemacro.organization.presentation.dto.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UserMapper {
    
    UserResponse toResponse(User user);
    
    List<UserResponse> toResponseList(List<User> users);
    
    User toEntity(CreateUserRequest request);
    
    void updateEntity(UpdateUserRequest request, @MappingTarget User user);
}
