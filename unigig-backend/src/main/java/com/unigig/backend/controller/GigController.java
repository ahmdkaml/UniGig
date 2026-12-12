package com.unigig.backend.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.unigig.backend.dto.CreateGigRequest;
import com.unigig.backend.dto.GigResponse;
import com.unigig.backend.dto.MyWorkGigResponse;
import com.unigig.backend.service.GigService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.unigig.backend.dto.MyWorkGigResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/gigs")
@RequiredArgsConstructor
public class GigController {
    private final GigService gigService;

    @GetMapping
    public ResponseEntity<Page<GigResponse>> searchOpenGigs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page
    ) {
        return ResponseEntity.ok(gigService.searchOpenGigs(keyword, categoryId, page));
    }

    @PostMapping
    public ResponseEntity<GigResponse> createGig(
        @Valid @RequestBody CreateGigRequest request,
        Authentication authentication
    ){
        GigResponse response = gigService.createGig(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
<<<<<<< HEAD
}
=======

    @GetMapping("/my-work")
    public ResponseEntity<Page<MyWorkGigResponse>> getMyWork(
            @RequestParam(defaultValue = "ongoing") String tab,
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication
    ) {
        Page<MyWorkGigResponse> response = gigService.getMyWork(tab, page, authentication);
        return ResponseEntity.ok(response);
    }
}
>>>>>>> cac89e2 (UG-56: add my-work endpoint with ongoing/finished tabs and pagination)
