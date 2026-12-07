package by.bsuir.task310.service;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.dto.UserRequestTo;
import by.bsuir.task310.dto.UserResponseTo;
import by.bsuir.task310.entity.User;
import by.bsuir.task310.exception.ApiException;
import by.bsuir.task310.mapper.UserMapper;
import by.bsuir.task310.repository.IssueRepository;
import by.bsuir.task310.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final IssueRepository issues;
    private final UserMapper mapper;
    private final RequestValidation validation;
    private final CacheAside cache;

    public UserService(UserRepository users, IssueRepository issues,
                       UserMapper mapper, RequestValidation validation, CacheAside cache) {
        this.users = users;
        this.issues = issues;
        this.mapper = mapper;
        this.validation = validation;
        this.cache = cache;
    }

    @Transactional
    public UserResponseTo create(UserRequestTo request) {
        validation.validate(request);
        requireUnique(request.login(), null);
        User entity = new User();
        mapper.update(request, entity);
        User saved = users.saveAndFlush(entity);
        cache.invalidateAfterCommit(CacheRegion.USER, saved.getId());
        return mapper.toResponse(saved);
    }

    public List<UserResponseTo> findAll() {
        return users.findAll(Sort.by("id")).stream().map(mapper::toResponse).toList();
    }

    public UserResponseTo findById(long id) {
        return mapper.toResponse(requireEntity(id));
    }

    @Transactional
    public UserResponseTo update(UserRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        long id = request.id();
        User entity = requireEntity(id);
        requireUnique(request.login(), id);
        mapper.update(request, entity);
        users.flush();
        cache.invalidateAfterCommit(CacheRegion.USER, id);
        return mapper.toResponse(entity);
    }

    @Transactional
    public void delete(long id) {
        User entity = requireEntity(id);
        if (issues.existsByUser_Id(id)) {
            throw new ApiException(40911, "User has issues");
        }
        users.delete(entity);
        users.flush();
        cache.invalidateAfterCommit(CacheRegion.USER, id);
    }

    private User requireEntity(long id) {
        return users.findById(id).orElseThrow(() -> new ApiException(40401, "User not found"));
    }

    private void requireUnique(String login, Long currentId) {
        boolean exists = currentId == null
                ? users.existsByLogin(login)
                : users.existsByLoginAndIdNot(login, currentId);
        if (exists) {
            throw new ApiException(currentId == null ? 40301 : 40901, "User login already exists");
        }
    }
}
