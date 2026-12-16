package by.burdo.distcomp.publisher.repository;

import by.burdo.distcomp.publisher.model.Sticker;

import java.util.Optional;

public interface StickerRepository extends BaseRepository<Sticker> {

    Optional<Sticker> findByName(String name);
}
