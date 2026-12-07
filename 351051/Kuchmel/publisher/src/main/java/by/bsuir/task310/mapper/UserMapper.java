package by.bsuir.task310.mapper;

import by.bsuir.task310.dto.UserRequestTo;
import by.bsuir.task310.dto.UserResponseTo;
import by.bsuir.task310.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "issues", ignore = true)
    void update(UserRequestTo request, @MappingTarget User entity);

    UserResponseTo toResponse(User entity);
}
