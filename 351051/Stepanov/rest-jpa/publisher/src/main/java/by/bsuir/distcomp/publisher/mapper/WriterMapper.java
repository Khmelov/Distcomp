package by.bsuir.distcomp.publisher.mapper;

import by.bsuir.distcomp.publisher.dto.WriterRequestTo;
import by.bsuir.distcomp.publisher.dto.WriterResponseTo;
import by.bsuir.distcomp.publisher.entity.Writer;
import org.springframework.stereotype.Component;

@Component
public class WriterMapper implements EntityMapper<Writer, WriterRequestTo, WriterResponseTo> {

    @Override
    public Writer toEntity(WriterRequestTo r) {
        Writer u = new Writer();
        u.setId(r.id());
        update(u, r);
        return u;
    }

    @Override
    public WriterResponseTo toResponse(Writer u) {
        return new WriterResponseTo(u.getId(), u.getLogin(), u.getPassword(),
                                  u.getFirstname(), u.getLastname());
    }

    @Override
    public void update(Writer u, WriterRequestTo r) {
        u.setLogin(r.login());
        u.setPassword(r.password());
        u.setFirstname(r.firstname());
        u.setLastname(r.lastname());
    }
}
