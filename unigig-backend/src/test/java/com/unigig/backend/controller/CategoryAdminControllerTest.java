package com.unigig.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.unigig.backend.entity.Category;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.CategoryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryAdminControllerTest {

    @Autowired MockMvc mvc;
    @Autowired CategoryRepository categories;
    @Autowired GigRepository gigs;
    @Autowired UserRepository users;

    @Test
    void listIsPublic() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanAdd() throws Exception {
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Photography\"}"))
           .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateIsRejected() throws Exception {
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Web Development\"}"))
           .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void nonAdminCannotAdd() throws Exception {
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Photography\"}"))
           .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void nonAdminCannotRemove() throws Exception {
        Category c = categories.save(Category.builder().name("Protected Cat").build());
        mvc.perform(delete("/api/categories/" + c.getId()))
           .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanRemoveUnusedCategory() throws Exception {
        Category c = categories.save(Category.builder().name("Temp Cat").build());
        mvc.perform(delete("/api/categories/" + c.getId()))
           .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void removeInUseIsBlocked() throws Exception {
        Category c = categories.save(Category.builder().name("Used Cat").build());
        User client = users.save(User.builder().fullName("Test Client")
                .email("category-test@example.com").passwordHash("x")
                .role(UserRole.CLIENT).build());
        gigs.save(Gig.builder().title("g").description("d").client(client).category(c).build());

        mvc.perform(delete("/api/categories/" + c.getId()))
           .andExpect(status().isConflict());
    }
}