package by.bsuir.distcomp.discussion.entity;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;
import org.springframework.data.cassandra.core.mapping.Indexed;

// Раздел по id позволяет читать и удалять комментарий без обхода всех стран.
@Table("tbl_notice")
public class Notice {
    @PrimaryKey
    private Long id;

    @Indexed
    @Column("story_id")
    private Long storyId;

    @Column("country")
    private String country = "BY";

    @Column("content")
    private String content;

    /** Состояние модерации: PENDING, APPROVE, DECLINE. */
    @Column("state")
    private String state;

    public Long getStoryId() { return storyId; }
    public void setStoryId(Long storyId) { this.storyId = storyId; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
}
