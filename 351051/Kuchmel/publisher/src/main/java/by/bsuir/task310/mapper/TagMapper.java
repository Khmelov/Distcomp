package by.bsuir.task310.mapper;

import by.bsuir.task310.dto.TagRequestTo;
import by.bsuir.task310.dto.TagResponseTo;
import by.bsuir.task310.entity.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface TagMapper {
    @Mapping(target = "issueTags", ignore = true)
    void update(TagRequestTo request, @MappingTarget Tag entity);

    TagResponseTo toResponse(Tag entity);
}
