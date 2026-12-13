package com.unigig.backend.service;

import com.unigig.backend.dto.ThreadSummaryResponse;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.ChatThreadRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatThreadRepository chatThreadRepository;
    private final GigRepository gigRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ThreadSummaryResponse> getThreadsForGig(Long gigId, Authentication authentication) {
        User currentUser = getAuthenticatedUser(authentication);

        if (currentUser.getRole() != UserRole.CLIENT && currentUser.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only clients can view all threads on a gig");
        }

        Gig gig = gigRepository.findById(gigId)
                .orElseThrow(() -> new EntityNotFoundException("Gig not found"));

        if (!gig.getClient().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not own this gig");
        }

        return chatThreadRepository.findByGigIdOrderByUpdatedAtDesc(gigId)
                .stream()
                .map(ThreadSummaryResponse::from)
                .toList();
    }

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }
}
