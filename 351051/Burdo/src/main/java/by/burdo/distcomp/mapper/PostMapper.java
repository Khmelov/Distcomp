package by.burdo.distcomp.mapper;

import by.burdo.distcomp.dto.request.PostRequestTo;
import by.burdo.distcomp.dto.response.PostResponseTo;
import by.burdo.distcomp.model.Post;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PostMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "news", ignore = true)
    Post toEntity(PostRequestTo request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "news", ignore = true)
    void updateEntity(@MappingTarget Post post, PostRequestTo request);

    @Mapping(target = "newsId", source = "news.id")
    PostResponseTo toResponse(Post post);

    List<PostResponseTo> toResponseList(List<Post> posts);
}
