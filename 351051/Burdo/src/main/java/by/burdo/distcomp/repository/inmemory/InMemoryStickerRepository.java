package by.burdo.distcomp.repository.inmemory;

import by.burdo.distcomp.model.Sticker;
import by.burdo.distcomp.repository.StickerRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class InMemoryStickerRepository extends InMemoryCrudRepository<Sticker> implements StickerRepository {

    @Override
    public Optional<Sticker> findByName(String name) {
        return findFirstMatching(sticker -> sticker.getName().equals(name));
    }

    @Override
    public List<Sticker> findAllById(Collection<Long> ids) {
        return findAllMatching(sticker -> ids.contains(sticker.getId()));
    }
}
