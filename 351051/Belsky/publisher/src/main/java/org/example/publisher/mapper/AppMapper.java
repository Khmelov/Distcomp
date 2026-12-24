package org.example.publisher.mapper;

import org.example.publisher.dto.EditorRequestTo;
import org.example.publisher.dto.EditorResponseTo;
import org.example.publisher.dto.IssueRequestTo;
import org.example.publisher.dto.IssueResponseTo;
import org.example.publisher.dto.LabelRequestTo;
import org.example.publisher.dto.LabelResponseTo;
import org.example.publisher.model.Editor;
import org.example.publisher.model.Issue;
import org.example.publisher.model.Label;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppMapper {

    Editor toEntity(EditorRequestTo dto);

    EditorResponseTo toDto(Editor entity);

    @Mapping(target = "editor", ignore = true)
    @Mapping(target = "labels", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "modified", ignore = true)
    Issue toEntity(IssueRequestTo dto);

    @Mapping(target = "editorId", source = "editor.id")
    IssueResponseTo toDto(Issue entity);

    Label toEntity(LabelRequestTo dto);

    LabelResponseTo toDto(Label entity);
}
