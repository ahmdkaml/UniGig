package com.unigig.backend.service;

import com.unigig.backend.dto.MessageResponse;
import com.unigig.backend.dto.ThreadSummaryResponse;
import com.unigig.backend.entity.*;
import com.unigig.backend.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatThreadRepository threads;
    private final ChatMessageRepository messages;
    private final GigRepository gigs;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<ThreadSummaryResponse> getThreadsForGig(Long gigId, Authentication authentication) {
        User user = currentUser(authentication);
        Gig gig = findGig(gigId);
        if (!gig.getClient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not own this gig");
        }
        return threads.findByGigIdOrderByUpdatedAtDesc(gigId).stream()
                .map(ThreadSummaryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ThreadSummaryResponse> getMyThreads(Authentication authentication) {
        return threads.findForUser(currentUser(authentication).getId()).stream()
                .map(ThreadSummaryResponse::from).toList();
    }

    @Transactional
    public ThreadSummaryResponse startThread(Long gigId, Authentication authentication) {
        User user = currentUser(authentication);
        if (user.getRole() != UserRole.FREELANCER && user.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only freelancers can start a conversation");
        }
        Gig gig = gigs.findByIdForUpdate(gigId)
                .orElseThrow(() -> new EntityNotFoundException("Gig not found"));
        if (gig.getClient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot contact yourself");
        }
        return threads.findByGigIdAndFreelancerId(gigId, user.getId())
                .map(ThreadSummaryResponse::from)
                .orElseGet(() -> {
                    if (gig.getStatus() != GigStatus.OPEN) {
                        throw new IllegalStateException("This gig is no longer open");
                    }
                    ChatThread thread = ChatThread.builder().gig(gig).freelancer(user)
                            .freelancerName(user.getFullName()).build();
                    return ThreadSummaryResponse.from(threads.save(thread));
                });
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(Long threadId, Authentication authentication) {
        participant(threadId, authentication);
        return messages.findByThreadIdOrderByCreatedAtAscIdAsc(threadId).stream()
                .map(MessageResponse::from).toList();
    }

    @Transactional
    public MessageResponse sendMessage(Long threadId, String body, Authentication authentication) {
        User user = currentUser(authentication);
        ChatThread thread = participant(threadId, authentication);
        if (thread.getStatus() != ThreadStatus.OPEN || thread.getGig().getStatus() == GigStatus.COMPLETED
                || thread.getGig().getStatus() == GigStatus.CANCELED) {
            throw new IllegalStateException("This conversation is closed");
        }
        ChatMessage message = new ChatMessage();
        message.setThread(thread);
        message.setSender(user);
        message.setBody(body.trim());
        thread.setUpdatedAt(Instant.now());
        return MessageResponse.from(messages.save(message));
    }

    @Transactional
    public ThreadSummaryResponse assign(Long gigId, Long threadId, Authentication authentication) {
        User user = currentUser(authentication);
        Gig gig = lockedGig(gigId);
        if (!gig.getClient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not own this gig");
        }
        if (gig.getStatus() != GigStatus.OPEN) {
            throw new IllegalStateException("Only open gigs can be assigned");
        }
        ChatThread thread = threads.findById(threadId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found"));
        User freelancer = thread.getFreelancer();
        if (!thread.getGig().getId().equals(gigId) || freelancer.getId().equals(user.getId())
                || (freelancer.getRole() != UserRole.FREELANCER && freelancer.getRole() != UserRole.BOTH)) {
            throw new IllegalStateException("Choose a freelancer from this gig's conversations");
        }
        gig.setAssignedFreelancer(freelancer);
        gig.setStatus(GigStatus.IN_PROGRESS);
        return ThreadSummaryResponse.from(thread);
    }

    @Transactional
    public ThreadSummaryResponse reopen(Long gigId, Long threadId, Authentication authentication) {
        User user = currentUser(authentication);
        Gig gig = lockedGig(gigId);
        if (!gig.getClient().getId().equals(user.getId())
                && (gig.getAssignedFreelancer() == null || !gig.getAssignedFreelancer().getId().equals(user.getId()))) {
            throw new AccessDeniedException("Only the client or assigned freelancer can reopen this gig");
        }
        if (gig.getStatus() != GigStatus.IN_PROGRESS || gig.getAssignedFreelancer() == null) {
            throw new IllegalStateException("Only assigned gigs in progress can be reopened");
        }
        ChatThread thread = threads.findById(threadId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found"));
        if (!thread.getGig().getId().equals(gigId)
                || !thread.getFreelancer().getId().equals(gig.getAssignedFreelancer().getId())) {
            throw new IllegalStateException("Choose the assigned freelancer's conversation");
        }
        gig.setAssignedFreelancer(null);
        gig.setStatus(GigStatus.OPEN);
        return ThreadSummaryResponse.from(thread);
    }

    private Gig lockedGig(Long id) {
        return gigs.findByIdForUpdate(id).orElseThrow(() -> new EntityNotFoundException("Gig not found"));
    }
    private ChatThread participant(Long threadId, Authentication authentication) {
        User user = currentUser(authentication);
        ChatThread thread = threads.findById(threadId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found"));
        if (!thread.getFreelancer().getId().equals(user.getId())
                && !thread.getGig().getClient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You are not part of this conversation");
        }
        return thread;
    }

    private Gig findGig(Long id) {
        return gigs.findById(id).orElseThrow(() -> new EntityNotFoundException("Gig not found"));
    }

    private User currentUser(Authentication authentication) {
        if (authentication == null) throw new AccessDeniedException("Authentication is required");
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }
}
