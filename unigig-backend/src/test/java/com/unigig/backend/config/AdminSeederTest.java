package com.unigig.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.UserRepository;

@SpringBootTest
@Transactional
class AdminSeederTest {

    private static final String EMAIL = "seeded.admin@unigig.test";
    private static final String PASSWORD = "Str0ng-Seed-Pass!";

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private AdminSeeder seeder(String email, String password) {
        return new AdminSeeder(userRepository, passwordEncoder, email, password, "UniGig Admin");
    }

    @Test
    void run_withCredentials_createsAdminWithHashedPassword() {
        seeder(EMAIL, PASSWORD).run(null);

        User admin = userRepository.findByEmail(EMAIL).orElseThrow();
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, admin.getPasswordHash())).isTrue();
    }

    @Test
    void run_withMixedCaseEmail_storesLowercasedEmailSoLoginWorks() {
        seeder("  Seeded.Admin@UniGig.test ", PASSWORD).run(null);

        assertThat(userRepository.findByEmail(EMAIL)).isPresent();
    }

    @Test
    void run_twice_doesNotCreateSecondAdmin() {
        long before = userRepository.count();
        AdminSeeder seeder = seeder(EMAIL, PASSWORD);

        seeder.run(null);
        seeder.run(null);

        assertThat(userRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void run_withoutCredentials_createsNothing() {
        long before = userRepository.count();

        seeder("", "").run(null);
        seeder(EMAIL, "").run(null);
        seeder("", PASSWORD).run(null);

        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    void run_whenEmailBelongsToNonAdmin_doesNotPromoteOrChangeIt() {
        userRepository.save(User.builder()
                .fullName("Existing Client")
                .email(EMAIL)
                .passwordHash("existing-hash")
                .role(UserRole.CLIENT)
                .build());

        seeder(EMAIL, PASSWORD).run(null);

        User after = userRepository.findByEmail(EMAIL).orElseThrow();
        assertThat(after.getRole()).isEqualTo(UserRole.CLIENT);
        assertThat(after.getPasswordHash()).isEqualTo("existing-hash");
    }
}