package by.burdo.distcomp.discussion.mapper;

import by.burdo.distcomp.discussion.dto.request.PostRequestTo;
import by.burdo.distcomp.discussion.dto.response.PostResponseTo;
import by.burdo.distcomp.discussion.model.Post;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PostMapper {

    @Mapping(target = "id", source = "id")
    @Mapping(target = "newsId", source = "request.newsId")
    @Mapping(target = "content", source = "request.content")
    @Mapping(target = "state", ignore = true)
    Post toEntity(Long id, PostRequestTo request);

    PostResponseTo toResponse(Post post);

    List<PostResponseTo> toResponseList(List<Post> posts);
}
