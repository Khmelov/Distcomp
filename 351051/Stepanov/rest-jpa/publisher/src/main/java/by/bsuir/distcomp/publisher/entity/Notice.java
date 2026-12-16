package by.bsuir.distcomp.publisher.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "tbl_notice")
public class Notice extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "story_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_tbl_notice_story"))
    private Story story;

    @Column(nullable = false, length = 2048)
    private String content;

    public Story getStory() { return story; }
    public void setStory(Story story) { this.story = story; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
