package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Sticker;

import java.util.Optional;

public interface StickerRepository extends BaseRepository<Sticker> {

    Optional<Sticker> findByName(String name);
}
