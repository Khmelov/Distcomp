package com.example.discussion.repository;

import com.example.discussion.model.Reaction;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReactionRepository extends CassandraRepository<Reaction, Reaction.Key> {

    @Query("SELECT * FROM tbl_reaction WHERE tweetid = ?0")
    List<Reaction> findByTweetId(Long tweetId);

    @Query("SELECT * FROM tbl_reaction WHERE id = ?0 ALLOW FILTERING")
    Optional<Reaction> findByIdOnly(Long id); // Должен быть Long
}