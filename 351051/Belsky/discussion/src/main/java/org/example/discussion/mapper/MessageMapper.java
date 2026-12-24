package org.example.discussion.mapper;

import org.example.discussion.dto.MessageRequestTo;
import org.example.discussion.dto.MessageResponseTo;
import org.example.discussion.model.Message;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MessageMapper {

    @Mapping(target = "country", ignore = true)
    @Mapping(target = "state", ignore = true)
    Message toEntity(MessageRequestTo dto);

    MessageResponseTo toDto(Message entity);
}
