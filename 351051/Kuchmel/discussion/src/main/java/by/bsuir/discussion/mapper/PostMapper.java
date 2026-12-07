package by.bsuir.discussion.mapper;

import by.bsuir.discussion.dto.PostRequestTo;
import by.bsuir.discussion.dto.PostResponseTo;
import by.bsuir.discussion.dto.PostState;
import by.bsuir.discussion.entity.Post;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PostMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "state", source = "state")
    Post toEntity(PostRequestTo request, String country, long id, PostState state);

    PostResponseTo toResponse(Post post);
}
