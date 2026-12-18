package com.unigig.backend.controller;

import com.unigig.backend.entity.*;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;
import com.unigig.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GigLifecycleControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired GigRepository gigs;
    @Autowired CategoryRepository categories;
    @Autowired JwtService jwt;

    private User client;
    private User freelancer;
    private Gig gig;

    @BeforeEach
    void setUp() {
        client = users.save(User.builder().fullName("Client").email("lifecycle-client@example.test")
                .passwordHash("test").role(UserRole.CLIENT).build());
        freelancer = users.save(User.builder().fullName("Freelancer").email("lifecycle-freelancer@example.test")
                .passwordHash("test").role(UserRole.FREELANCER).build());
        gig = gigs.save(Gig.builder().title("Campus project").description("Project work")
                .category(categories.findAll().getFirst()).client(client).assignedFreelancer(freelancer)
                .status(GigStatus.IN_PROGRESS).build());
    }

    @Test
    void deliverRequestChangesDeliverAgainAndAccept() throws Exception {
        String worker = "Bearer " + jwt.generateToken(freelancer);
        String owner = "Bearer " + jwt.generateToken(client);
        MockMultipartFile file = new MockMultipartFile("file", "work.txt", "text/plain", "work".getBytes());
        mvc.perform(multipart("/api/gigs/{id}/deliver", gig.getId()).file(file)
                        .param("note", "First version").header("Authorization", worker))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fileName").value("work.txt"));
        mvc.perform(get("/api/gigs/{id}/delivery/file", gig.getId()).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(content().bytes("work".getBytes()));
        mvc.perform(post("/api/gigs/{id}/review", gig.getId()).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"accepted\":false}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/gigs/{id}/review", gig.getId()).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"accepted\":false,\"note\":\"Revise layout\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewNote").value("Revise layout"));
        mvc.perform(multipart("/api/gigs/{id}/deliver", gig.getId()).param("note", "Updated")
                        .param("link", "https://example.com/work").header("Authorization", worker))
                .andExpect(status().isOk());
        mvc.perform(post("/api/gigs/{id}/review", gig.getId()).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"accepted\":true}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/gigs/{id}/cancel", gig.getId()).header("Authorization", owner))
                .andExpect(status().isConflict());
    }

    @Test
    void deliveryRequiresAssignedFreelancerAndWork() throws Exception {
        mvc.perform(multipart("/api/gigs/{id}/deliver", gig.getId()).param("note", "Done")
                        .header("Authorization", "Bearer " + jwt.generateToken(client)))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/gigs/{id}/deliver", gig.getId()).param("note", "Done")
                        .header("Authorization", "Bearer " + jwt.generateToken(freelancer)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownerCanCancelOpenGig() throws Exception {
        gig.setStatus(GigStatus.OPEN);
        mvc.perform(post("/api/gigs/{id}/cancel", gig.getId())
                        .header("Authorization", "Bearer " + jwt.generateToken(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELED"));
    }
}
