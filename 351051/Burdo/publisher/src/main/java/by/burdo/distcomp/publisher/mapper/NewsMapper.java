package by.burdo.distcomp.publisher.mapper;

import by.burdo.distcomp.publisher.dto.request.NewsRequestTo;
import by.burdo.distcomp.publisher.dto.response.NewsResponseTo;
import by.burdo.distcomp.publisher.model.News;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface NewsMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "modified", ignore = true)
    @Mapping(target = "editor", ignore = true)
    @Mapping(target = "stickers", ignore = true)
    News toEntity(NewsRequestTo request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "modified", ignore = true)
    @Mapping(target = "editor", ignore = true)
    @Mapping(target = "stickers", ignore = true)
    void updateEntity(@MappingTarget News news, NewsRequestTo request);

    @Mapping(target = "editorId", source = "editor.id")
    NewsResponseTo toResponse(News news);

    List<NewsResponseTo> toResponseList(List<News> news);
}
