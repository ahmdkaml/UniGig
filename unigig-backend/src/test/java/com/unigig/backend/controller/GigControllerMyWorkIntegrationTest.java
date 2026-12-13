package com.unigig.backend.controller;

import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;
import com.unigig.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.in;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GigControllerMyWorkIntegrationTest {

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
    private User freelancer;
    private User otherFreelancer;
    private User bothRoleUser;
    private Category category;

    @BeforeEach
    void setUp() {
        client = createUser("mywork.client@unigig.test", "Client Owner", UserRole.CLIENT);
        freelancer = createUser("mywork.freelancer@unigig.test", "Salma Freelancer", UserRole.FREELANCER);
        otherFreelancer = createUser("mywork.other@unigig.test", "Other Freelancer", UserRole.FREELANCER);
        bothRoleUser = createUser("mywork.both@unigig.test", "Karim Both", UserRole.BOTH);
        category = categoryRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> categoryRepository.save(Category.builder().name("My Work Category").build()));
    }

    private User createUser(String email, String fullName, UserRole role) {
        return userRepository.save(User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(role)
                .build());
    }

    private Gig saveGig(String title, GigStatus status, User assignee) {
        return gigRepository.save(Gig.builder()
                .title(title)
                .description("Description for " + title)
                .status(status)
                .client(client)
                .assignedFreelancer(assignee)
                .category(category)
                .build());
    }

    @Test
    void getMyWork_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/gigs/my-work"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyWork_clientOnly_returns403() throws Exception {
        String token = jwtService.generateToken(client);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getMyWork_invalidTab_returns400() throws Exception {
        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "unknown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getMyWork_freelancerOngoingTab_returnsOnlyOwnInProgressAndDeliveredPaginatedByTen() throws Exception {
        for (int i = 1; i <= 11; i++) {
            saveGig("Ongoing In Progress " + i, GigStatus.IN_PROGRESS, freelancer);
        }
        saveGig("Ongoing Delivered", GigStatus.DELIVERED, freelancer);

        // Non-ongoing or other-assignee gigs that must not appear
        saveGig("My Open Gig", GigStatus.OPEN, freelancer);
        saveGig("My Completed Gig", GigStatus.COMPLETED, freelancer);
        saveGig("My Canceled Gig", GigStatus.CANCELED, freelancer);
        saveGig("Other Freelancer Ongoing Gig", GigStatus.IN_PROGRESS, otherFreelancer);

        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "ongoing")
                        .param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.content[*].status", everyItem(in(new String[]{"IN_PROGRESS", "DELIVERED"}))))
                .andExpect(jsonPath("$.content[0].clientName").value("Client Owner"))
                .andExpect(jsonPath("$.content[0].budget").doesNotExist());

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "ongoing")
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void getMyWork_freelancerFinishedTab_returnsOnlyOwnCompletedGigs() throws Exception {
        saveGig("Finished One", GigStatus.COMPLETED, freelancer);
        saveGig("Ongoing Still Active", GigStatus.IN_PROGRESS, freelancer);
        saveGig("Other Freelancer Finished", GigStatus.COMPLETED, otherFreelancer);

        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "finished"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Finished One"))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"));
    }

    @Test
    void getMyWork_bothRole_returns200WithOwnAssignedGigs() throws Exception {
        saveGig("Dual Role Task", GigStatus.DELIVERED, bothRoleUser);

        String token = jwtService.generateToken(bothRoleUser);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "ongoing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Dual Role Task"))
                .andExpect(jsonPath("$.content[0].status").value("DELIVERED"));
    }

    @Test
    void getMyWork_emptyTab_returnsEmptyPage() throws Exception {
        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(get("/api/gigs/my-work")
                        .header("Authorization", "Bearer " + token)
                        .param("tab", "finished"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.empty").value(true));
    }
}
