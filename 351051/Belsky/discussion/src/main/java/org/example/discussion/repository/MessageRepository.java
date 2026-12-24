package org.example.discussion.repository;

import org.example.discussion.model.Message;
import org.springframework.data.cassandra.repository.CassandraRepository;

public interface MessageRepository extends CassandraRepository<Message, Long> {
}
