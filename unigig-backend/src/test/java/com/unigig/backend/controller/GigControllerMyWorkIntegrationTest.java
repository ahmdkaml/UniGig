package com.unigig.backend.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.unigig.backend.dto.MyWorkGigResponse;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.UserRepository;
import com.unigig.backend.security.JwtService;
import com.unigig.backend.service.GigService;

@WebMvcTest(GigController.class)
class GigControllerMyWorkIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GigService gigService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void getMyWork_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/gigs/my-work"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "client@test.edu")
    void getMyWork_clientOnly_returns403() throws Exception {
        when(gigService.getMyWork(eq("ongoing"), eq(0), any()))
                .thenThrow(new org.springframework.security.access.AccessDeniedException("Forbidden"));

        mockMvc.perform(get("/api/gigs/my-work"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyWork_freelancer_returns200WithPagedRows() throws Exception {
        User freelancer = User.builder().id(1L).email("free@test.edu").fullName("Free").role(UserRole.FREELANCER).build();
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(freelancer, null, List.of());
        MyWorkGigResponse row = new MyWorkGigResponse(
                101L,
                "Logo Design",
                "Ahmed",
                BigDecimal.valueOf(120),
                GigStatus.DELIVERED,
                Instant.parse("2026-12-01T10:00:00Z")
        );

        when(gigService.getMyWork(eq("ongoing"), eq(0), any()))
                .thenReturn(new PageImpl<>(List.of(row)));

        mockMvc.perform(get("/api/gigs/my-work").param("tab", "ongoing").param("page", "0").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Logo Design"))
                .andExpect(jsonPath("$.content[0].status").value("DELIVERED"));
    }
}