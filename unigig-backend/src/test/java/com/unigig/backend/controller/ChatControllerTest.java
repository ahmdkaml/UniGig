package com.unigig.backend.controller;

import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.ChatThread;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.ThreadStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.ChatThreadRepository;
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

import java.time.Instant;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private GigRepository gigRepository;

    @Autowired
    private ChatThreadRepository chatThreadRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User ownerClient;
    private User otherClient;
    private User freelancerOne;
    private User freelancerTwo;
    private Gig gig;

    @BeforeEach
    void setUp() {
        ownerClient = userRepository.save(User.builder()
                .fullName("Owner Client")
                .email("owner.client@unigig.test")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(UserRole.CLIENT)
                .build());

        otherClient = userRepository.save(User.builder()
                .fullName("Other Client")
                .email("other.client@unigig.test")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(UserRole.CLIENT)
                .build());

        freelancerOne = userRepository.save(User.builder()
                .fullName("Salma Freelancer")
                .email("salma.chat@unigig.test")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(UserRole.FREELANCER)
                .build());

        freelancerTwo = userRepository.save(User.builder()
                .fullName("Youssef Freelancer")
                .email("youssef.chat@unigig.test")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(UserRole.FREELANCER)
                .build());

        Category category = categoryRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .name("Web Development")
                        .build()));

        gig = gigRepository.save(Gig.builder()
                .title("Build Campus Portal")
                .description("Full-stack portal for student clubs")
                .status(GigStatus.OPEN)
                .client(ownerClient)
                .category(category)
                .build());
    }

    @Test
    void getThreadsForGig_asOwnerClient_returnsThreadsOrderedByUpdatedAtDesc() throws Exception {
        Instant now = Instant.now();
        ChatThread olderThread = chatThreadRepository.saveAndFlush(ChatThread.builder()
                .gig(gig)
                .freelancer(freelancerOne)
                .freelancerName(freelancerOne.getFullName())
                .status(ThreadStatus.OPEN)
                .updatedAt(now.minusSeconds(300))
                .build());

        ChatThread newerThread = chatThreadRepository.saveAndFlush(ChatThread.builder()
                .gig(gig)
                .freelancer(freelancerTwo)
                .freelancerName(freelancerTwo.getFullName())
                .status(ThreadStatus.OPEN)
                .updatedAt(now)
                .build());

        String token = jwtService.generateToken(ownerClient);

        mockMvc.perform(get("/api/gigs/{gigId}/threads", gig.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(newerThread.getId()))
                .andExpect(jsonPath("$[0].gigId").value(gig.getId()))
                .andExpect(jsonPath("$[0].gigTitle").value("Build Campus Portal"))
                .andExpect(jsonPath("$[0].gigStatus").value("OPEN"))
                .andExpect(jsonPath("$[0].assignedFreelancerId").isEmpty())
                .andExpect(jsonPath("$[0].clientId").value(ownerClient.getId()))
                .andExpect(jsonPath("$[0].clientName").value("Owner Client"))
                .andExpect(jsonPath("$[0].freelancerId").value(freelancerTwo.getId()))
                .andExpect(jsonPath("$[0].freelancerName").value("Youssef Freelancer"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[1].id").value(olderThread.getId()))
                .andExpect(jsonPath("$[1].freelancerName").value("Salma Freelancer"));
    }

    @Test
    void getThreadsForGig_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/gigs/{gigId}/threads", gig.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getThreadsForGig_asFreelancer_returns403() throws Exception {
        String token = jwtService.generateToken(freelancerOne);

        mockMvc.perform(get("/api/gigs/{gigId}/threads", gig.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getThreadsForGig_asNonOwnerClient_returns403() throws Exception {
        String token = jwtService.generateToken(otherClient);

        mockMvc.perform(get("/api/gigs/{gigId}/threads", gig.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getThreadsForGig_whenGigDoesNotExist_returns404() throws Exception {
        String token = jwtService.generateToken(ownerClient);

        mockMvc.perform(get("/api/gigs/{gigId}/threads", 999_999L)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
    @Test
    void participantsCanExchangeMessages() throws Exception {
        String freelancer = "Bearer " + jwtService.generateToken(freelancerOne);
        String client = "Bearer " + jwtService.generateToken(ownerClient);
        mockMvc.perform(post("/api/gigs/{id}/threads", gig.getId())
                        .header("Authorization", freelancer))
                .andExpect(status().isOk());
        long threadId = chatThreadRepository.findByGigIdAndFreelancerId(gig.getId(), freelancerOne.getId())
                .orElseThrow().getId();

        mockMvc.perform(post("/api/threads/{id}/messages", threadId)
                        .header("Authorization", freelancer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Hello client\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/threads/{id}/messages", threadId)
                        .header("Authorization", client)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Hello freelancer\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/threads/{id}/messages", threadId)
                        .header("Authorization", client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].body").value("Hello client"))
                .andExpect(jsonPath("$[1].body").value("Hello freelancer"));
    }
    @Test
    void ownerCanAssignAndFreelancerCanStepDown() throws Exception {
        ChatThread thread = chatThreadRepository.saveAndFlush(ChatThread.builder()
                .gig(gig).freelancer(freelancerOne).freelancerName(freelancerOne.getFullName()).build());
        String client = "Bearer " + jwtService.generateToken(ownerClient);
        String freelancer = "Bearer " + jwtService.generateToken(freelancerOne);
        String other = "Bearer " + jwtService.generateToken(otherClient);
        String path = "/api/gigs/{gigId}/threads/{threadId}";

        mockMvc.perform(post(path + "/assign", gig.getId(), thread.getId())
                        .header("Authorization", other))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path + "/assign", gig.getId(), thread.getId())
                        .header("Authorization", client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gigStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignedFreelancerId").value(freelancerOne.getId()));
        mockMvc.perform(post(path + "/assign", gig.getId(), thread.getId())
                        .header("Authorization", client))
                .andExpect(status().isConflict());
        mockMvc.perform(post(path + "/reopen", gig.getId(), thread.getId())
                        .header("Authorization", freelancer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gigStatus").value("OPEN"))
                .andExpect(jsonPath("$.assignedFreelancerId").isEmpty());
    }
}
