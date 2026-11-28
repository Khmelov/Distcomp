package com.example.tweetapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReactionRequestTo {
    // ДОБАВЛЕНО: поле id для приема из тела PUT-запроса
    private Long id;

    @NotNull
    private Long tweetId;

    @NotBlank
    @Size(min = 2, max = 2048)
    private String content;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTweetId() { return tweetId; }
    public void setTweetId(Long tweetId) { this.tweetId = tweetId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}