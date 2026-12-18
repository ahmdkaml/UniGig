package com.unigig.backend.service;

import com.unigig.backend.dto.DeliveryResponse;
import com.unigig.backend.dto.GigResponse;
import com.unigig.backend.dto.ReviewDeliveryRequest;
import com.unigig.backend.entity.*;
import com.unigig.backend.repository.DeliveryRepository;
import com.unigig.backend.repository.GigRepository;
import com.unigig.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;

@Service
@RequiredArgsConstructor
public class GigLifecycleService {
    private final GigRepository gigs;
    private final UserRepository users;
    private final DeliveryRepository deliveries;

    @Transactional
    public DeliveryResponse deliver(Long id, String note, String link, MultipartFile file, Authentication auth) {
        User user = currentUser(auth);
        Gig gig = lockedGig(id);
        if (gig.getAssignedFreelancer() == null || !gig.getAssignedFreelancer().getId().equals(user.getId())) {
            throw new AccessDeniedException("Only the assigned freelancer can deliver");
        }
        requireStatus(gig, GigStatus.IN_PROGRESS);
        String cleanLink = link == null ? "" : link.trim();
        if (note == null || note.isBlank() || note.length() > 4000
                || (cleanLink.isEmpty() && (file == null || file.isEmpty()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add a link or file and a short note");
        }
        if (!cleanLink.isEmpty()) {
            try {
                URI uri = URI.create(cleanLink);
                if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                        || uri.getHost() == null || cleanLink.length() > 2048) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid web link");
            }
        }
        Delivery delivery = new Delivery();
        delivery.setGig(gig);
        delivery.setNote(note.trim());
        delivery.setLink(cleanLink.isEmpty() ? null : cleanLink);
        if (file != null && !file.isEmpty()) {
            if (file.getSize() > 5 * 1024 * 1024) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File must be 5 MB or smaller");
            }
            String name = file.getOriginalFilename();
            delivery.setFileName(name == null ? "delivery" : name.replace('\\', '/').replaceAll(".*/", "").substring(
                    Math.max(0, (name.replace('\\', '/').replaceAll(".*/", "").length() - 255))));
            try {
                delivery.setFileData(file.getBytes());
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the file");
            }
        }
        gig.setStatus(GigStatus.DELIVERED);
        return DeliveryResponse.from(deliveries.save(delivery));
    }

    @Transactional
    public DeliveryResponse review(Long id, ReviewDeliveryRequest request, Authentication auth) {
        User user = currentUser(auth);
        Gig gig = lockedGig(id);
        requireOwner(gig, user);
        requireStatus(gig, GigStatus.DELIVERED);
        if (!request.accepted() && (request.note() == null || request.note().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add a note when requesting changes");
        }
        Delivery delivery = latest(id);
        delivery.setReviewNote(request.note() == null ? null : request.note().trim());
        gig.setStatus(request.accepted() ? GigStatus.COMPLETED : GigStatus.IN_PROGRESS);
        return DeliveryResponse.from(delivery);
    }

    @Transactional
    public GigResponse cancel(Long id, Authentication auth) {
        User user = currentUser(auth);
        Gig gig = lockedGig(id);
        requireOwner(gig, user);
        requireStatus(gig, GigStatus.OPEN);
        gig.setStatus(GigStatus.CANCELED);
        return GigResponse.from(gig);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(Long id, Authentication auth) {
        return DeliveryResponse.from(getParticipantDelivery(id, auth));
    }

    @Transactional(readOnly = true)
    public Delivery getParticipantDelivery(Long id, Authentication auth) {
        User user = currentUser(auth);
        Gig gig = gigs.findById(id).orElseThrow(() -> new EntityNotFoundException("Gig not found"));
        if (!gig.getClient().getId().equals(user.getId())
                && (gig.getAssignedFreelancer() == null || !gig.getAssignedFreelancer().getId().equals(user.getId()))) {
            throw new AccessDeniedException("Only gig participants can view deliveries");
        }
        return latest(id);
    }

    private Delivery latest(Long id) {
        return deliveries.findFirstByGigIdOrderByIdDesc(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery not found"));
    }

    private Gig lockedGig(Long id) {
        return gigs.findByIdForUpdate(id).orElseThrow(() -> new EntityNotFoundException("Gig not found"));
    }

    private void requireOwner(Gig gig, User user) {
        if (!gig.getClient().getId().equals(user.getId())) throw new AccessDeniedException("You do not own this gig");
    }

    private void requireStatus(Gig gig, GigStatus status) {
        if (gig.getStatus() != status) throw new IllegalStateException("Gig must be " + status);
    }

    private User currentUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new AccessDeniedException("Authentication is required");
        return users.findByEmail(auth.getName()).orElseThrow(() -> new EntityNotFoundException("User not found"));
    }
}
