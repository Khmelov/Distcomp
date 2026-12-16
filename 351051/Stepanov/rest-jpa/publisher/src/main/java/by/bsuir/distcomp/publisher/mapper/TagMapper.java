package by.bsuir.distcomp.publisher.mapper;

import by.bsuir.distcomp.publisher.dto.TagRequestTo;
import by.bsuir.distcomp.publisher.dto.TagResponseTo;
import by.bsuir.distcomp.publisher.entity.Tag;
import org.springframework.stereotype.Component;

@Component
public class TagMapper implements EntityMapper<Tag, TagRequestTo, TagResponseTo> {

    @Override
    public Tag toEntity(TagRequestTo r) {
        Tag t = new Tag();
        t.setId(r.id());
        update(t, r);
        return t;
    }

    @Override
    public TagResponseTo toResponse(Tag t) {
        return new TagResponseTo(t.getId(), t.getName());
    }

    @Override
    public void update(Tag t, TagRequestTo r) {
        t.setName(r.name());
    }
}
