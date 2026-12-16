package by.bsuir.distcomp.publisher.entity;


public class Notice extends BaseEntity {

    private Story story;

    private String content;

    public Story getStory() { return story; }
    public void setStory(Story story) { this.story = story; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
