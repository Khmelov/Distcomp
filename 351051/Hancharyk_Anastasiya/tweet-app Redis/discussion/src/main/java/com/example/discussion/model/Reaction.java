package com.example.discussion.model;

import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

import java.io.Serializable;
import java.util.Objects;

@Table("tbl_reaction")
public class Reaction {

    @PrimaryKeyClass
    public static class Key implements Serializable {
        @PrimaryKeyColumn(name = "tweetid", type = PrimaryKeyType.PARTITIONED)
        private Long tweetId;

        @PrimaryKeyColumn(name = "id", type = PrimaryKeyType.CLUSTERED)
        private Long id;

        public Key() {}
        public Key(Long tweetId, Long id) { this.tweetId = tweetId; this.id = id; }
        public Long getTweetId() { return tweetId; }
        public void setTweetId(Long tweetId) { this.tweetId = tweetId; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Key key)) return false;
            return Objects.equals(tweetId, key.tweetId) && Objects.equals(id, key.id);
        }
        @Override public int hashCode() { return Objects.hash(tweetId, id); }
    }

    @PrimaryKey
    private Key key;

    @Column("content")
    private String content;

    @Column("state")
    private String state; // PENDING, APPROVE, DECLINE

    public Reaction() {}
    public Reaction(Key key, String content) { this.key = key; this.content = content; }
    public Key getKey() { return key; }
    public void setKey(Key key) { this.key = key; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
}