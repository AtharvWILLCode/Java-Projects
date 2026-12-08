package com.example.IronWall.Repository;

import com.example.IronWall.Entities.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    List<Message> findBySenderIdAndReceiverIdOrderByTimestamp(String senderId, String receiverId);
}
