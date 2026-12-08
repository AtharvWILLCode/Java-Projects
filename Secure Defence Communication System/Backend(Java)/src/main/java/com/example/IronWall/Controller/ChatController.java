package com.example.IronWall.Controller;

import com.example.IronWall.Entities.Message;
import com.example.IronWall.Service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    // Client sends to /app/send (STOMP)
    @MessageMapping("/send")
    public void sendMessage(@Payload Message message) {
        try {
            Message saved = chatService.saveMessage(message);
            System.out.println("Successfully saved message with ID: " + saved.getId());

            // broadcast to receiver's topic subscription
            messagingTemplate.convertAndSend("/topic/messages/" + saved.getReceiverId(), saved);
            System.out.println("Sent message to receiver: " + saved.getReceiverId());
        } catch (Exception e) {
            System.err.println("An unexpected error occurred during message save: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
