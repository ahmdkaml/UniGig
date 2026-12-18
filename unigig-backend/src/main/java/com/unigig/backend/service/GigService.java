package com.unigig.backend.service;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Sort;

import com.unigig.backend.dto.ClientGigResponse;
import com.unigig.backend.dto.CreateGigRequest;
import com.unigig.backend.dto.GigResponse;
import com.unigig.backend.dto.MyWorkGigResponse;
import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GigService {

    private static final int PAGE_SIZE = 10;
    private final GigRepository gigRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional
    public GigResponse createGig(CreateGigRequest request, Authentication authentication) {
        User client = resolveAuthenticatedUser(authentication);

        if (client.getRole() != UserRole.CLIENT && client.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only clients can post gigs");
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found"));

        Gig gig = Gig.builder()
                .title(request.title().trim())
                .description(request.description().trim())
                .status(GigStatus.OPEN)
                .client(client)
                .category(category)
                .build();

        Gig savedGig = gigRepository.save(gig);
        return GigResponse.from(savedGig);
    }

    @Transactional(readOnly = true)
    public Page<GigResponse> searchOpenGigs(String keyword, Long categoryId, int page) {
        int safePage = Math.max(0, page);
        String normalizedKeyword = (keyword == null) ? null : keyword.trim();
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE);

        return gigRepository
                .searchByStatusAndFilters(GigStatus.OPEN, categoryId, normalizedKeyword, pageable)
                .map(GigResponse::from);
    }

    private User resolveAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        if (authentication.getPrincipal() instanceof User user) {
            return user;
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    @Transactional(readOnly = true)
    public Page<MyWorkGigResponse> getMyWork(String tab, int page, Authentication authentication) {
        User user = resolveAuthenticatedUser(authentication);

        if (user.getRole() != UserRole.FREELANCER && user.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only freelancers or users with both roles can view my work");
        }

        String normalizedTab = (tab == null || tab.isBlank()) ? "ongoing" : tab.trim().toLowerCase();
        List<GigStatus> targetStatuses = switch (normalizedTab) {
            case "ongoing" -> List.of(GigStatus.IN_PROGRESS, GigStatus.DELIVERED);
            case "finished" -> List.of(GigStatus.COMPLETED);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid tab parameter. Expected 'ongoing' or 'finished'"
            );
        };

        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE);

        return gigRepository
                .findByAssignedFreelancerIdAndStatusInOrderByUpdatedAtDesc(user.getId(), targetStatuses, pageable)
                .map(MyWorkGigResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ClientGigResponse> getMyGigs(String status, int page, Authentication authentication) {
        User user = resolveAuthenticatedUser(authentication);

        if (user.getRole() != UserRole.CLIENT && user.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only clients or users with both roles can view their gigs");
        }

        GigStatus statusFilter = parseStatusFilter(status);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                PAGE_SIZE,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );

        Page<Gig> gigs = (statusFilter == null)
                ? gigRepository.findByClientId(user.getId(), pageable)
                : gigRepository.findByClientIdAndStatus(user.getId(), statusFilter, pageable);

        return gigs.map(ClientGigResponse::from);
    }

    private GigStatus parseStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return GigStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status parameter. Expected one of: OPEN, IN_PROGRESS, DELIVERED, COMPLETED, CANCELED"
            );
        }
    }
}
