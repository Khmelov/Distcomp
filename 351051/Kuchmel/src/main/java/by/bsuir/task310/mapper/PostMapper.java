package by.bsuir.task310.mapper;

import by.bsuir.task310.dto.PostRequestTo;
import by.bsuir.task310.dto.PostResponseTo;
import by.bsuir.task310.entity.Post;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PostMapper {
    @Mapping(target = "issue", ignore = true)
    void update(PostRequestTo request, @MappingTarget Post entity);

    @Mapping(target = "issueId", source = "issue.id")
    PostResponseTo toResponse(Post entity);
}
