package com.unigig.backend.service;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.unigig.backend.dto.ClientGigResponse;
import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class GigServiceMyGigsTest {

    @Mock
    private GigRepository gigRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private GigService gigService;

    private Authentication authFor(User user) {
        return new UsernamePasswordAuthenticationToken(user, null, List.of());
    }

    private User userWithRole(long id, UserRole role) {
        return User.builder().id(id).email("u" + id + "@test.edu").fullName("User " + id).role(role).build();
    }

    @Test
    void getMyGigs_noStatus_queriesOwnerGigsNewestFirstWithPageSize10() {
        User client = userWithRole(2L, UserRole.CLIENT);
        User freelancer = userWithRole(5L, UserRole.FREELANCER);
        Gig gig = Gig.builder()
                .id(10L)
                .title("Build API")
                .client(client)
                .assignedFreelancer(freelancer)
                .category(Category.builder().id(1L).name("Coding").build())
                .status(GigStatus.IN_PROGRESS)
                .createdAt(Instant.now())
                .build();
        when(gigRepository.findByClientId(eq(2L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(gig)));

        Page<ClientGigResponse> result = gigService.getMyGigs(null, 0, authFor(client));

        assertEquals(1, result.getContent().size());
        assertEquals("Build API", result.getContent().get(0).title());
        assertEquals("Coding", result.getContent().get(0).categoryName());
        assertEquals("User 5", result.getContent().get(0).assigneeName());

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(gigRepository).findByClientId(eq(2L), pageable.capture());
        verify(gigRepository, never()).findByClientIdAndStatus(any(), any(), any());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(10, pageable.getValue().getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("createdAt").getDirection());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("id").getDirection());
    }

    @Test
    void getMyGigs_blankStatus_isTreatedAsNoFilter() {
        User client = userWithRole(2L, UserRole.CLIENT);
        when(gigRepository.findByClientId(eq(2L), any(Pageable.class))).thenReturn(Page.empty());

        gigService.getMyGigs("  ", 0, authFor(client));

        verify(gigRepository).findByClientId(eq(2L), any(Pageable.class));
        verify(gigRepository, never()).findByClientIdAndStatus(any(), any(), any());
    }

    @Test
    void getMyGigs_withStatus_queriesOwnerAndStatus() {
        User client = userWithRole(2L, UserRole.BOTH);
        when(gigRepository.findByClientIdAndStatus(eq(2L), eq(GigStatus.DELIVERED), any(Pageable.class)))
                .thenReturn(Page.empty());

        gigService.getMyGigs("delivered", 1, authFor(client));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(gigRepository).findByClientIdAndStatus(eq(2L), eq(GigStatus.DELIVERED), pageable.capture());
        verify(gigRepository, never()).findByClientId(any(), any());
        assertEquals(1, pageable.getValue().getPageNumber());
    }

    @Test
    void getMyGigs_negativePage_isClampedToZero() {
        User client = userWithRole(2L, UserRole.CLIENT);
        when(gigRepository.findByClientId(eq(2L), any(Pageable.class))).thenReturn(Page.empty());

        gigService.getMyGigs(null, -3, authFor(client));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(gigRepository).findByClientId(eq(2L), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
    }

    @Test
    void getMyGigs_invalidStatus_throwsBadRequest() {
        User client = userWithRole(2L, UserRole.CLIENT);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gigService.getMyGigs("NOPE", 0, authFor(client)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(gigRepository, never()).findByClientId(any(), any());
    }

    @Test
    void getMyGigs_freelancerOnly_throwsAccessDenied() {
        User freelancer = userWithRole(5L, UserRole.FREELANCER);

        assertThrows(AccessDeniedException.class,
                () -> gigService.getMyGigs(null, 0, authFor(freelancer)));
        verify(gigRepository, never()).findByClientId(any(), any());
    }

    @Test
    void getMyGigs_adminRole_throwsAccessDenied() {
        User admin = userWithRole(9L, UserRole.ADMIN);

        assertThrows(AccessDeniedException.class,
                () -> gigService.getMyGigs(null, 0, authFor(admin)));
    }

    @Test
    void getMyGigs_unassignedGig_hasNullAssigneeName() {
        User client = userWithRole(2L, UserRole.CLIENT);
        Gig gig = Gig.builder()
                .id(11L)
                .title("Open Gig")
                .client(client)
                .category(Category.builder().id(1L).name("Design").build())
                .status(GigStatus.OPEN)
                .build();
        when(gigRepository.findByClientId(eq(2L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(gig)));

        Page<ClientGigResponse> result = gigService.getMyGigs(null, 0, authFor(client));

        assertNull(result.getContent().get(0).assigneeName());
    }
}