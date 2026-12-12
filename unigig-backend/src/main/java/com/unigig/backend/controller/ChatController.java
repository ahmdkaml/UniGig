package com.unigig.backend.controller;

import com.unigig.backend.dto.ThreadSummaryResponse;
import com.unigig.backend.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/gigs/{gigId}/threads")
    public ResponseEntity<List<ThreadSummaryResponse>> getThreadsForGig(
            @PathVariable Long gigId,
            Authentication authentication) {
        return ResponseEntity.ok(chatService.getThreadsForGig(gigId, authentication));
    }
}
