package com.example.tweetapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching // <-- Включаем кеширование
public class TweetAppApplication {
    public static void main(String[] args) {
        SpringApplication.run(TweetAppApplication.class, args);
    }
}