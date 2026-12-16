package by.burdo.distcomp.publisher.mapper;

import by.burdo.distcomp.publisher.dto.request.EditorRequestTo;
import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.model.Editor;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EditorMapper {

    @Mapping(target = "id", ignore = true)
    Editor toEntity(EditorRequestTo request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(@MappingTarget Editor editor, EditorRequestTo request);

    EditorResponseTo toResponse(Editor editor);

    List<EditorResponseTo> toResponseList(List<Editor> editors);
}
