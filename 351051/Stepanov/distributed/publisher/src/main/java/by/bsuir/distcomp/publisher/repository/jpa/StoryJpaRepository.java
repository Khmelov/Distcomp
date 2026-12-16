package by.bsuir.distcomp.publisher.repository.jpa;

import by.bsuir.distcomp.publisher.entity.Story;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StoryJpaRepository extends JpaRepository<Story, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Story> {

    Optional<Story> findByTitle(String title);

    /** Поиск историй по имени метки (Task310, дополнительные функции). */
    @Query("select distinct t from Story t join t.tags tag where tag.name = :name")
    List<Story> findByTagName(@Param("name") String name);

    /** Поиск с фильтрацией, пагинацией и сортировкой (Task320). */
    @Query("""
           select distinct t from Story t
             left join t.tags tag
             join t.writer u
            where (:tagName  is null or tag.name = :tagName)
              and (:tagId    is null or tag.id   = :tagId)
              and (:login    is null or u.login  = :login)
              and (:title    is null or lower(t.title)   like lower(concat('%', :title, '%')))
              and (:content  is null or lower(t.content) like lower(concat('%', :content, '%')))
           """)
    Page<Story> search(@Param("tagName") String tagName,
                       @Param("tagId") Long tagId,
                       @Param("login") String login,
                       @Param("title") String title,
                       @Param("content") String content,
                       Pageable pageable);
}
