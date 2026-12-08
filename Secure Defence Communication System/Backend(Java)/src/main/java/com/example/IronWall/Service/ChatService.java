package com.example.IronWall.Service;

import com.example.IronWall.Entities.Message;
import com.example.IronWall.Repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final MessageRepository messageRepo;

    public Message saveMessage(Message message) {
        message.setTimestamp(System.currentTimeMillis());
        message.setStatus("SENT");
        System.out.println("Saving message: " + message);
        return messageRepo.save(message);
    }
}
