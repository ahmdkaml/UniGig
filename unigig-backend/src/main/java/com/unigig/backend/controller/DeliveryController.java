package com.unigig.backend.controller;

import com.unigig.backend.dto.DeliveryResponse;
import com.unigig.backend.dto.GigResponse;
import com.unigig.backend.dto.ReviewDeliveryRequest;
import com.unigig.backend.entity.Delivery;
import com.unigig.backend.service.GigLifecycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.persistence.EntityNotFoundException;

@RestController
@RequestMapping("/api/gigs/{id}")
@RequiredArgsConstructor
public class DeliveryController {
    private final GigLifecycleService lifecycle;

    @PostMapping(value = "/deliver", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DeliveryResponse deliver(@PathVariable Long id, @RequestParam String note,
                                    @RequestParam(required = false) String link,
                                    @RequestParam(required = false) MultipartFile file, Authentication auth) {
        return lifecycle.deliver(id, note, link, file, auth);
    }

    @GetMapping("/delivery")
    public DeliveryResponse getDelivery(@PathVariable Long id, Authentication auth) {
        return lifecycle.getDelivery(id, auth);
    }

    @GetMapping("/delivery/file")
    public ResponseEntity<byte[]> download(@PathVariable Long id, Authentication auth) {
        Delivery delivery = lifecycle.getParticipantDelivery(id, auth);
        if (delivery.getFileData() == null) throw new EntityNotFoundException("File not found");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(delivery.getFileName()).build().toString())
                .body(delivery.getFileData());
    }

    @PostMapping("/review")
    public DeliveryResponse review(@PathVariable Long id, @Valid @RequestBody ReviewDeliveryRequest request,
                                   Authentication auth) {
        return lifecycle.review(id, request, auth);
    }

    @PostMapping("/cancel")
    public GigResponse cancel(@PathVariable Long id, Authentication auth) {
        return lifecycle.cancel(id, auth);
    }
}
