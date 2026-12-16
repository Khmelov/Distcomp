package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Sticker;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StickerRepository extends CrudRepository<Sticker> {

    Optional<Sticker> findByName(String name);

    List<Sticker> findAllById(Collection<Long> ids);
}
