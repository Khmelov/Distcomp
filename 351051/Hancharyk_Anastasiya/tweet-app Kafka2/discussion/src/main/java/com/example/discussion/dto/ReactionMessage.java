package com.example.discussion.dto;

public class ReactionMessage {
    private Long id;
    private Long tweetId;
    private String content;
    private String state;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTweetId() { return tweetId; }
    public void setTweetId(Long tweetId) { this.tweetId = tweetId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
}