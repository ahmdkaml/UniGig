package com.unigig.backend.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import com.unigig.backend.dto.MyWorkGigResponse;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class GigServiceMyWorkTest {

    @Mock
    private GigRepository gigRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private GigService gigService;

    @Test
    void getMyWork_ongoingTab_queriesInProgressAndDeliveredWithPageSize10() {
        User freelancer = User.builder().id(5L).email("f@test.edu").fullName("Freelancer").role(UserRole.FREELANCER).build();
        User client = User.builder().id(2L).email("c@test.edu").fullName("Client One").role(UserRole.CLIENT).build();
        Gig gig = Gig.builder()
                .id(10L)
                .title("Build API")
                .client(client)
                .assignedFreelancer(freelancer)
                .budget(BigDecimal.valueOf(250))
                .status(GigStatus.IN_PROGRESS)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        Authentication auth = new UsernamePasswordAuthenticationToken(freelancer, null, List.of());
        when(gigRepository.findByAssignedFreelancerIdAndStatusInOrderByUpdatedAtDesc(
                eq(5L),
                eq(List.of(GigStatus.IN_PROGRESS, GigStatus.DELIVERED)),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(gig)));

        Page<MyWorkGigResponse> result = gigService.getMyWork("ongoing", 0, auth);

        assertEquals(1, result.getContent().size());
        assertEquals("Build API", result.getContent().get(0).title());
        assertEquals("Client One", result.getContent().get(0).clientName());
        verify(gigRepository).findByAssignedFreelancerIdAndStatusInOrderByUpdatedAtDesc(
                eq(5L),
                eq(List.of(GigStatus.IN_PROGRESS, GigStatus.DELIVERED)),
                any(Pageable.class)
        );
    }

    @Test
    void getMyWork_finishedTab_queriesCompletedOnly() {
        User user = User.builder().id(6L).email("b@test.edu").fullName("Both Role").role(UserRole.BOTH).build();
        Authentication auth = new UsernamePasswordAuthenticationToken("b@test.edu", null, List.of());
        when(userRepository.findByEmail("b@test.edu")).thenReturn(Optional.of(user));
        when(gigRepository.findByAssignedFreelancerIdAndStatusInOrderByUpdatedAtDesc(
                eq(6L),
                eq(List.of(GigStatus.COMPLETED)),
                any(Pageable.class)
        )).thenReturn(Page.empty());

        Page<MyWorkGigResponse> result = gigService.getMyWork("finished", 0, auth);

        assertEquals(0, result.getTotalElements());
    }

    @Test
    void getMyWork_clientOnlyRole_throwsAccessDenied() {
        User clientOnly = User.builder().id(3L).email("client@test.edu").fullName("Client").role(UserRole.CLIENT).build();
        Authentication auth = new UsernamePasswordAuthenticationToken(clientOnly, null, List.of());

        assertThrows(AccessDeniedException.class, () -> gigService.getMyWork("ongoing", 0, auth));
    }
}