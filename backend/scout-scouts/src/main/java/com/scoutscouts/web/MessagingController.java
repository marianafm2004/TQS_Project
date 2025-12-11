package com.scoutscouts.web;

import com.scoutscouts.service.MessagingService;
import com.scoutscouts.web.dto.MessageDtos.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@CrossOrigin(origins = "*")
public class MessagingController {

    private final MessagingService messagingService;

    public MessagingController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationSummary>> getConversations(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(messagingService.getMyConversations(userId));
    }

    @GetMapping("/conversations/{conversationId}")
    public ResponseEntity<List<MessageDetail>> getMessages(@RequestHeader("X-User-Id") Long userId, @PathVariable Long conversationId) {
        return ResponseEntity.ok(messagingService.getMessages(userId, conversationId));
    }

    @PostMapping
    public ResponseEntity<MessageDetail> sendMessage(@RequestHeader("X-User-Id") Long userId, @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(messagingService.sendMessage(userId, request));
    }
}