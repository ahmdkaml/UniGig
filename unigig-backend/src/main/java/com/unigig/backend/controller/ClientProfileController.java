package com.unigig.backend.controller;

import com.unigig.backend.dto.ClientProfileRequest;
import com.unigig.backend.dto.ClientProfileResponse;
import com.unigig.backend.service.ClientProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients/me")
@RequiredArgsConstructor
public class ClientProfileController {

    private final ClientProfileService clientProfileService;

    @GetMapping
    public ResponseEntity<ClientProfileResponse> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(clientProfileService.getMyProfile(authentication.getName()));
    }

    @PutMapping
    public ResponseEntity<ClientProfileResponse> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody ClientProfileRequest request) {
        return ResponseEntity.ok(clientProfileService.updateMyProfile(authentication.getName(), request));
    }
}
