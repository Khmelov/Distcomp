package by.bsuir.task310.mapper;

import by.bsuir.task310.dto.IssueRequestTo;
import by.bsuir.task310.dto.IssueResponseTo;
import by.bsuir.task310.entity.Issue;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface IssueMapper {
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "posts", ignore = true)
    @Mapping(target = "issueTags", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "modified", ignore = true)
    void update(IssueRequestTo request, @MappingTarget Issue entity);

    @Mapping(target = "userId", source = "user.id")
    IssueResponseTo toResponse(Issue entity);
}
