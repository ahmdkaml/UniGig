package com.unigig.backend.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;
import com.unigig.backend.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GigControllerMineIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private GigRepository gigRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User client;
    private User otherClient;
    private User freelancer;
    private User bothRoleUser;
    private Category category;

    @BeforeEach
    void setUp() {
        client = createUser("mine.client@unigig.test", "Client Owner", UserRole.CLIENT);
        otherClient = createUser("mine.other@unigig.test", "Other Client", UserRole.CLIENT);
        freelancer = createUser("mine.freelancer@unigig.test", "Salma Freelancer", UserRole.FREELANCER);
        bothRoleUser = createUser("mine.both@unigig.test", "Karim Both", UserRole.BOTH);
        category = categoryRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> categoryRepository.save(Category.builder().name("Mine Category").build()));
    }

    private User createUser(String email, String fullName, UserRole role) {
        return userRepository.save(User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(role)
                .build());
    }

    private Gig saveGig(User owner, String title, GigStatus status, User assignee) {
        return gigRepository.save(Gig.builder()
                .title(title)
                .description("Description for " + title)
                .status(status)
                .client(owner)
                .assignedFreelancer(assignee)
                .category(category)
                .build());
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    @Test
    void getMyGigs_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/gigs/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyGigs_freelancerOnly_returns403() throws Exception {
        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(freelancer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getMyGigs_clientRole_returnsOnlyOwnGigs() throws Exception {
        saveGig(client, "My Gig", GigStatus.OPEN, null);
        saveGig(otherClient, "Someone Else's Gig", GigStatus.OPEN, null);
        saveGig(otherClient, "Someone Else's Assigned Gig", GigStatus.IN_PROGRESS, freelancer);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("My Gig"));
    }

    @Test
    void getMyGigs_returnsRowFieldsAndNoBudget() throws Exception {
        saveGig(client, "Assigned Gig", GigStatus.IN_PROGRESS, freelancer);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Assigned Gig"))
                .andExpect(jsonPath("$.content[0].categoryName").value(category.getName()))
                .andExpect(jsonPath("$.content[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.content[0].assigneeName").value("Salma Freelancer"))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].budget").doesNotExist());
    }

    @Test
    void getMyGigs_unassignedGig_hasNullAssigneeName() throws Exception {
        saveGig(client, "Unassigned Gig", GigStatus.OPEN, null);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].assigneeName").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void getMyGigs_ordersNewestFirst() throws Exception {
        saveGig(client, "Gig 1", GigStatus.OPEN, null);
        saveGig(client, "Gig 2", GigStatus.OPEN, null);
        saveGig(client, "Gig 3", GigStatus.OPEN, null);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Gig 3", "Gig 2", "Gig 1")));
    }

    @Test
    void getMyGigs_statusFilter_returnsOnlyMatchingStatus() throws Exception {
        saveGig(client, "Open Gig", GigStatus.OPEN, null);
        saveGig(client, "Delivered Gig One", GigStatus.DELIVERED, freelancer);
        saveGig(client, "Delivered Gig Two", GigStatus.DELIVERED, freelancer);
        saveGig(client, "Completed Gig", GigStatus.COMPLETED, freelancer);
        saveGig(otherClient, "Other Client Delivered Gig", GigStatus.DELIVERED, freelancer);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client))
                        .param("status", "DELIVERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].status", everyItem(is("DELIVERED"))))
                .andExpect(jsonPath("$.content[*].title", contains("Delivered Gig Two", "Delivered Gig One")));
    }

    @Test
    void getMyGigs_invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client))
                        .param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getMyGigs_paginatesByTen() throws Exception {
        for (int i = 1; i <= 11; i++) {
            saveGig(client, "Paged Gig " + i, GigStatus.OPEN, null);
        }

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client))
                        .param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client))
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Paged Gig 1"))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void getMyGigs_bothRole_returns200() throws Exception {
        saveGig(bothRoleUser, "Dual Role Gig", GigStatus.OPEN, null);

        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(bothRoleUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Dual Role Gig"));
    }

    @Test
    void getMyGigs_noGigs_returnsEmptyPage() throws Exception {
        mockMvc.perform(get("/api/gigs/mine")
                        .header("Authorization", bearer(client)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.empty").value(true));
    }
}