package com.unigig.backend.controller;

import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.UserRepository;
import com.unigig.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClientProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User createAndSaveUser(String email, String fullName, UserRole role) {
        return userRepository.save(User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(role)
                .build());
    }

    @Test
    void getMyProfile_clientRole_returns200() throws Exception {
        User client = createAndSaveUser("client.profile@alexu.edu.eg", "Nour Client", UserRole.CLIENT);
        String token = jwtService.generateToken(client);

        mockMvc.perform(get("/api/clients/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(client.getId()))
                .andExpect(jsonPath("$.fullName").value("Nour Client"))
                .andExpect(jsonPath("$.email").value("client.profile@alexu.edu.eg"))
                .andExpect(jsonPath("$.role").value("CLIENT"));
    }

    @Test
    void getMyProfile_bothRole_returns200() throws Exception {
        User bothUser = createAndSaveUser("both.profile@alexu.edu.eg", "Karim Dual", UserRole.BOTH);
        String token = jwtService.generateToken(bothUser);

        mockMvc.perform(get("/api/clients/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(bothUser.getId()))
                .andExpect(jsonPath("$.fullName").value("Karim Dual"))
                .andExpect(jsonPath("$.role").value("BOTH"));
    }

    @Test
    void getMyProfile_freelancerRole_returns403() throws Exception {
        User freelancer = createAndSaveUser("free.client@alexu.edu.eg", "Salma", UserRole.FREELANCER);
        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(get("/api/clients/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getMyProfile_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/clients/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateMyProfile_validClientRequest_returns200AndTrimsName() throws Exception {
        User client = createAndSaveUser("client.update@alexu.edu.eg", "Old Name", UserRole.CLIENT);
        String token = jwtService.generateToken(client);

        mockMvc.perform(put("/api/clients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "  New Client Name  "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(client.getId()))
                .andExpect(jsonPath("$.fullName").value("New Client Name"))
                .andExpect(jsonPath("$.email").value("client.update@alexu.edu.eg"))
                .andExpect(jsonPath("$.role").value("CLIENT"));
    }

    @Test
    void updateMyProfile_blankFullName_returns400WithFieldError() throws Exception {
        User client = createAndSaveUser("client.blank@alexu.edu.eg", "Nour Client", UserRole.CLIENT);
        String token = jwtService.generateToken(client);

        mockMvc.perform(put("/api/clients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void updateMyProfile_freelancerRole_returns403() throws Exception {
        User freelancer = createAndSaveUser("free.update@alexu.edu.eg", "Salma", UserRole.FREELANCER);
        String token = jwtService.generateToken(freelancer);

        mockMvc.perform(put("/api/clients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Should Fail"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void updateMyProfile_unauthenticated_returns401() throws Exception {
        mockMvc.perform(put("/api/clients/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Anon"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }
}
