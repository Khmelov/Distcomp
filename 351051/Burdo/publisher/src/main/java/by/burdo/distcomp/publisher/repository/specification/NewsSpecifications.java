package by.burdo.distcomp.publisher.repository.specification;

import by.burdo.distcomp.publisher.dto.request.NewsSearchFilter;
import by.burdo.distcomp.publisher.model.News;
import by.burdo.distcomp.publisher.model.Sticker;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class NewsSpecifications {

    private NewsSpecifications() {
    }

    public static Specification<News> matching(NewsSearchFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.editorLogin() != null) {
                predicates.add(builder.equal(root.join("editor").get("login"), filter.editorLogin()));
            }
            if (filter.title() != null) {
                predicates.add(containsIgnoreCase(builder, root.get("title"), filter.title()));
            }
            if (filter.content() != null) {
                predicates.add(containsIgnoreCase(builder, root.get("content"), filter.content()));
            }
            addStickerPredicates(predicates, root, query, builder, "name", filter.stickerNames());
            addStickerPredicates(predicates, root, query, builder, "id", filter.stickerIds());
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate containsIgnoreCase(CriteriaBuilder builder,
                                                jakarta.persistence.criteria.Path<String> field, String fragment) {
        return builder.like(builder.lower(field), "%" + fragment.toLowerCase(Locale.ROOT) + "%");
    }

    private static void addStickerPredicates(List<Predicate> predicates, Root<News> root, CriteriaQuery<?> query,
                                             CriteriaBuilder builder, String stickerField, Collection<?> values) {
        if (values == null) {
            return;
        }
        for (Object value : values) {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<News> news = subquery.from(News.class);
            Join<News, Sticker> sticker = news.join("stickers");
            subquery.select(news.get("id"))
                    .where(builder.equal(news.get("id"), root.get("id")),
                            builder.equal(sticker.get(stickerField), value));
            predicates.add(builder.exists(subquery));
        }
    }
}
