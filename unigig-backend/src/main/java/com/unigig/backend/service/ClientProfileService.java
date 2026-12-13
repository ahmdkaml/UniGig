package com.unigig.backend.service;

import com.unigig.backend.dto.ClientProfileRequest;
import com.unigig.backend.dto.ClientProfileResponse;
import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClientProfileService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ClientProfileResponse getMyProfile(String email) {
        return ClientProfileResponse.from(findClient(email));
    }

    @Transactional
    public ClientProfileResponse updateMyProfile(String email, ClientProfileRequest request) {
        User client = findClient(email);
        client.setFullName(request.fullName().trim());
        return ClientProfileResponse.from(userRepository.save(client));
    }

    private User findClient(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (user.getRole() != UserRole.CLIENT && user.getRole() != UserRole.BOTH) {
            throw new AccessDeniedException("Only client accounts can edit a client profile");
        }
        return user;
    }
}
