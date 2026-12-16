package by.burdo.distcomp.publisher.mapper;

import by.burdo.distcomp.publisher.dto.request.StickerRequestTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import by.burdo.distcomp.publisher.model.Sticker;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface StickerMapper {

    @Mapping(target = "id", ignore = true)
    Sticker toEntity(StickerRequestTo request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(@MappingTarget Sticker sticker, StickerRequestTo request);

    StickerResponseTo toResponse(Sticker sticker);

    List<StickerResponseTo> toResponseList(List<Sticker> stickers);
}
