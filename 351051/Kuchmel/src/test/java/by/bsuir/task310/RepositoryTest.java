package by.bsuir.task310;

import by.bsuir.task310.entity.Issue;
import by.bsuir.task310.entity.IssueTag;
import by.bsuir.task310.entity.Post;
import by.bsuir.task310.entity.Tag;
import by.bsuir.task310.entity.User;
import by.bsuir.task310.repository.CrudRepository;
import by.bsuir.task310.repository.IssueRepository;
import by.bsuir.task310.repository.IssueTagRepository;
import by.bsuir.task310.repository.PostRepository;
import by.bsuir.task310.repository.TagRepository;
import by.bsuir.task310.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(PostgresTestConfig.class)
@Transactional
class RepositoryTest {
    private static final long MISSING_ID = Long.MAX_VALUE;
    private static final String PREFIX = "repository-test-";
    private static final Instant NOW = Instant.parse("2026-01-01T12:34:56.123456Z");

    @Autowired
    private UserRepository users;
    @Autowired
    private IssueRepository issues;
    @Autowired
    private TagRepository tags;
    @Autowired
    private PostRepository posts;
    @Autowired
    private IssueTagRepository issueTags;
    @Autowired
    private EntityManager entityManager;

    @Test
    void usersSupportCrudAndQueries() {
        var first = users.saveAndFlush(user(PREFIX + "b"));
        var second = users.saveAndFlush(user(PREFIX + "a"));
        var unrelated = users.saveAndFlush(user("unrelated"));
        Long id = first.getId();
        assertThat(id).isPositive().isNotEqualTo(second.getId());
        assertThat(unrelated.getId()).isPositive();
        entityManager.clear();

        var stored = users.findById(id).orElseThrow();
        assertThat(stored.getLogin()).isEqualTo(PREFIX + "b");
        assertQueries(users, "login", second.getId(), id);

        stored.setLogin(PREFIX + "updated");
        users.saveAndFlush(stored);
        entityManager.clear();
        assertThat(users.findById(id).orElseThrow().getLogin()).isEqualTo(PREFIX + "updated");
        users.deleteById(id);
        users.flush();
        assertThat(users.findById(id)).isEmpty();
    }

    @Test
    void issuesSupportCrudAndQueries() {
        User user = users.saveAndFlush(user(PREFIX + "owner"));
        var first = issues.saveAndFlush(issue(user, PREFIX + "b"));
        var second = issues.saveAndFlush(issue(user, PREFIX + "a"));
        var unrelated = issues.saveAndFlush(issue(user, "unrelated"));
        Long id = first.getId();
        assertThat(id).isPositive().isNotEqualTo(second.getId());
        assertThat(unrelated.getId()).isPositive();
        entityManager.clear();

        var stored = issues.findById(id).orElseThrow();
        assertThat(stored.getTitle()).isEqualTo(PREFIX + "b");
        assertThat(stored.getUser().getId()).isEqualTo(user.getId());
        assertThat(stored.getCreated()).isEqualTo(NOW);
        assertQueries(issues, "title", second.getId(), id);

        stored.setTitle(PREFIX + "updated");
        issues.saveAndFlush(stored);
        entityManager.clear();
        assertThat(issues.findById(id).orElseThrow().getTitle()).isEqualTo(PREFIX + "updated");
        issues.deleteById(id);
        issues.flush();
        assertThat(issues.findById(id)).isEmpty();
    }

    @Test
    void tagsSupportCrudAndQueries() {
        var first = tags.saveAndFlush(tag(PREFIX + "b"));
        var second = tags.saveAndFlush(tag(PREFIX + "a"));
        var unrelated = tags.saveAndFlush(tag("unrelated"));
        Long id = first.getId();
        assertThat(id).isPositive().isNotEqualTo(second.getId());
        assertThat(unrelated.getId()).isPositive();
        entityManager.clear();

        var stored = tags.findById(id).orElseThrow();
        assertThat(stored.getName()).isEqualTo(PREFIX + "b");
        assertQueries(tags, "name", second.getId(), id);

        stored.setName(PREFIX + "updated");
        tags.saveAndFlush(stored);
        entityManager.clear();
        assertThat(tags.findById(id).orElseThrow().getName()).isEqualTo(PREFIX + "updated");
        tags.deleteById(id);
        tags.flush();
        assertThat(tags.findById(id)).isEmpty();
    }

    @Test
    void postsSupportCrudAndQueries() {
        User user = users.saveAndFlush(user(PREFIX + "owner"));
        Issue issue = issues.saveAndFlush(issue(user, PREFIX + "parent"));
        var first = posts.saveAndFlush(post(issue, PREFIX + "b"));
        var second = posts.saveAndFlush(post(issue, PREFIX + "a"));
        var unrelated = posts.saveAndFlush(post(issue, "unrelated"));
        Long id = first.getId();
        assertThat(id).isPositive().isNotEqualTo(second.getId());
        assertThat(unrelated.getId()).isPositive();
        entityManager.clear();

        var stored = posts.findById(id).orElseThrow();
        assertThat(stored.getContent()).isEqualTo(PREFIX + "b");
        assertThat(stored.getIssue().getId()).isEqualTo(issue.getId());
        assertQueries(posts, "content", second.getId(), id);

        stored.setContent(PREFIX + "updated");
        posts.saveAndFlush(stored);
        entityManager.clear();
        assertThat(posts.findById(id).orElseThrow().getContent()).isEqualTo(PREFIX + "updated");
        posts.deleteById(id);
        posts.flush();
        assertThat(posts.findById(id)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "issue", "tag"})
    void postgresEnforcesUniqueFields(String entity) {
        switch (entity) {
            case "user" -> {
                users.saveAndFlush(user(PREFIX + "unique"));
                assertSqlState("23505", () -> users.saveAndFlush(user(PREFIX + "unique")));
            }
            case "issue" -> {
                User owner = users.saveAndFlush(user(PREFIX + "owner"));
                issues.saveAndFlush(issue(owner, PREFIX + "unique"));
                assertSqlState("23505", () -> issues.saveAndFlush(issue(owner, PREFIX + "unique")));
            }
            case "tag" -> {
                tags.saveAndFlush(tag(PREFIX + "unique"));
                assertSqlState("23505", () -> tags.saveAndFlush(tag(PREFIX + "unique")));
            }
            default -> throw new IllegalArgumentException(entity);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"issue-user", "post-issue", "link-issue", "link-tag"})
    void postgresEnforcesForeignKeys(String relation) {
        switch (relation) {
            case "issue-user" -> {
                User missing = entityManager.getReference(User.class, MISSING_ID);
                assertSqlState("23503", () -> issues.saveAndFlush(issue(missing, PREFIX + "orphan")));
            }
            case "post-issue" -> {
                Issue missing = entityManager.getReference(Issue.class, MISSING_ID);
                assertSqlState("23503", () -> posts.saveAndFlush(post(missing, "Orphan post")));
            }
            case "link-issue" -> {
                Issue missing = entityManager.getReference(Issue.class, MISSING_ID);
                Tag tag = tags.saveAndFlush(tag(PREFIX + "tag"));
                assertSqlState("23503", () -> issueTags.saveAndFlush(link(missing, tag)));
            }
            case "link-tag" -> {
                Issue issue = issues.saveAndFlush(issue(users.saveAndFlush(user(PREFIX + "owner")), PREFIX + "issue"));
                Tag missing = entityManager.getReference(Tag.class, MISSING_ID);
                assertSqlState("23503", () -> issueTags.saveAndFlush(link(issue, missing)));
            }
            default -> throw new IllegalArgumentException(relation);
        }
    }

    @Test
    void postgresChecksTextLength() {
        assertSqlState("23514", () -> tags.saveAndFlush(tag("x")));
    }

    @Test
    void storesIssueTagAsAnEntityAndAllowsMultipleLinksOnBothSides() {
        User owner = users.saveAndFlush(user(PREFIX + "owner"));
        Issue firstIssue = issues.saveAndFlush(issue(owner, PREFIX + "first issue"));
        Issue secondIssue = issues.saveAndFlush(issue(owner, PREFIX + "second issue"));
        Tag firstTag = tags.saveAndFlush(tag(PREFIX + "first tag"));
        Tag secondTag = tags.saveAndFlush(tag(PREFIX + "second tag"));
        IssueTag first = issueTags.saveAndFlush(link(firstIssue, firstTag));
        IssueTag second = issueTags.saveAndFlush(link(firstIssue, secondTag));
        IssueTag third = issueTags.saveAndFlush(link(secondIssue, firstTag));
        assertThat(first.getId()).isPositive();
        entityManager.clear();

        IssueTag stored = issueTags.findById(first.getId()).orElseThrow();
        assertThat(stored.getIssue().getId()).isEqualTo(firstIssue.getId());
        assertThat(stored.getTag().getId()).isEqualTo(firstTag.getId());
        assertThat(stored.getIssue().getIssueTags()).extracting(IssueTag::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(stored.getTag().getIssueTags()).extracting(IssueTag::getId)
                .containsExactlyInAnyOrder(first.getId(), third.getId());
        issueTags.delete(stored);
        issueTags.flush();
        assertThat(issueTags.findById(first.getId())).isEmpty();
    }

    @Test
    void postgresRejectsDuplicateIssueTagPairs() {
        User owner = users.saveAndFlush(user(PREFIX + "owner"));
        Issue issue = issues.saveAndFlush(issue(owner, PREFIX + "issue"));
        Tag tag = tags.saveAndFlush(tag(PREFIX + "tag"));
        issueTags.saveAndFlush(link(issue, tag));
        assertSqlState("23505", () -> issueTags.saveAndFlush(link(issue, tag)));
    }

    private <T> void assertQueries(CrudRepository<T, Long> repository, String field,
                                   long firstId, long secondId) {
        Specification<T> filter = (root, query, builder) -> builder.like(root.get(field), PREFIX + "%");
        Sort sort = Sort.by(field);
        assertThat(repository.findAll(filter, sort)).extracting(this::idOf).containsExactly(firstId, secondId);
        var page = repository.findAll(filter, PageRequest.of(1, 1, sort));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(this::idOf).containsExactly(secondId);
    }

    private Long idOf(Object entity) {
        return (Long) entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
    }

    private static void assertSqlState(String state, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(SQLException.class)
                .rootCause().extracting(cause -> ((SQLException) cause).getSQLState()).isEqualTo(state);
    }

    private static User user(String login) {
        User user = new User();
        user.setLogin(login);
        user.setPassword("sample-password");
        user.setFirstname("Ed");
        user.setLastname("Example");
        return user;
    }

    private static Issue issue(User user, String title) {
        Issue issue = new Issue();
        issue.setUser(user);
        issue.setTitle(title);
        issue.setContent("Issue content");
        issue.setCreated(NOW);
        issue.setModified(NOW);
        return issue;
    }

    private static Tag tag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tag;
    }

    private static Post post(Issue issue, String content) {
        Post post = new Post();
        post.setIssue(issue);
        post.setContent(content);
        return post;
    }

    private static IssueTag link(Issue issue, Tag tag) {
        IssueTag link = new IssueTag();
        link.setIssue(issue);
        link.setTag(tag);
        return link;
    }
}
