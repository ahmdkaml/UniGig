package com.unigig.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.unigig.backend.repository.UserRepository;

public class AdminSeeder implements ApplicationRunner {
    public AdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       String email, String password, String fullName) {}

    @Override
    public void run(ApplicationArguments args) {}
}