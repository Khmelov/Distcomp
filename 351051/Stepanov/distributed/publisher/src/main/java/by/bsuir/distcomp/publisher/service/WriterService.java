package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.WriterRequestTo;
import by.bsuir.distcomp.publisher.dto.WriterResponseTo;
import by.bsuir.distcomp.publisher.entity.Writer;
import by.bsuir.distcomp.publisher.exception.DuplicateException;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import by.bsuir.distcomp.publisher.mapper.WriterMapper;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@Service
@Transactional
public class WriterService {

    private final GenericRepository<Writer, Long> repository;
    private final WriterMapper mapper;

    public WriterService(GenericRepository<Writer, Long> repository, WriterMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public WriterResponseTo create(WriterRequestTo request) {
        boolean duplicate = repository.findAll().stream()
                .anyMatch(u -> u.getLogin().equals(request.login()));
        if (duplicate) {
            throw new DuplicateException("Writer with login=%s already exists".formatted(request.login()));
        }
        Writer entity = mapper.toEntity(request);
        entity.setId(null);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public WriterResponseTo findById(Long id) {
        return mapper.toResponse(get(id));
    }

    @Transactional(readOnly = true)
    public List<WriterResponseTo> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<WriterResponseTo> select(Selection selection) {
        return repository.select("login", selection).stream().map(mapper::toResponse).toList();
    }

    public WriterResponseTo update(WriterRequestTo request) {
        Writer entity = get(request.id());
        mapper.update(entity, request);
        return mapper.toResponse(repository.save(entity));
    }

    public WriterResponseTo patch(Long id, WriterRequestTo request) {
        Writer entity = get(id);
        if (request.login() != null) entity.setLogin(request.login());
        if (request.password() != null) entity.setPassword(request.password());
        if (request.firstname() != null) entity.setFirstname(request.firstname());
        if (request.lastname() != null) entity.setLastname(request.lastname());
        return mapper.toResponse(repository.save(entity));
    }

    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new NotFoundException("Writer", id);
        }
    }

    public Writer get(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Writer", id));
    }
}
