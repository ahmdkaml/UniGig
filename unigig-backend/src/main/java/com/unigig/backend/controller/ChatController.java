package com.unigig.backend.controller;

import com.unigig.backend.dto.*;
import com.unigig.backend.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;

    @GetMapping("/gigs/{gigId}/threads")
    public List<ThreadSummaryResponse> getThreadsForGig(@PathVariable Long gigId, Authentication auth) {
        return chatService.getThreadsForGig(gigId, auth);
    }

    @PostMapping("/gigs/{gigId}/threads")
    public ThreadSummaryResponse startThread(@PathVariable Long gigId, Authentication auth) {
        return chatService.startThread(gigId, auth);
    }

    @PostMapping("/gigs/{gigId}/threads/{threadId}/assign")
    public ThreadSummaryResponse assign(@PathVariable Long gigId, @PathVariable Long threadId, Authentication auth) {
        return chatService.assign(gigId, threadId, auth);
    }

    @PostMapping("/gigs/{gigId}/threads/{threadId}/reopen")
    public ThreadSummaryResponse reopen(@PathVariable Long gigId, @PathVariable Long threadId, Authentication auth) {
        return chatService.reopen(gigId, threadId, auth);
    }
    @GetMapping("/threads")
    public List<ThreadSummaryResponse> getMyThreads(Authentication auth) {
        return chatService.getMyThreads(auth);
    }

    @GetMapping("/threads/{threadId}/messages")
    public List<MessageResponse> getMessages(@PathVariable Long threadId, Authentication auth) {
        return chatService.getMessages(threadId, auth);
    }

    @PostMapping("/threads/{threadId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse sendMessage(@PathVariable Long threadId, @Valid @RequestBody MessageRequest request,
                                       Authentication auth) {
        return chatService.sendMessage(threadId, request.body(), auth);
    }
}
