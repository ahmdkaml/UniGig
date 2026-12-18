package com.unigig.backend.repository;

import com.unigig.backend.entity.ChatThread;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatThreadRepository extends JpaRepository<ChatThread, Long> {
    @Query("""
            SELECT t FROM ChatThread t
            JOIN FETCH t.gig g
            JOIN FETCH g.client
            JOIN FETCH t.freelancer
            WHERE g.id = :gigId
            ORDER BY t.updatedAt DESC
            """)
    List<ChatThread> findByGigIdOrderByUpdatedAtDesc(@Param("gigId") Long gigId);

    Optional<ChatThread> findByGigIdAndFreelancerId(Long gigId, Long freelancerId);

    @Query("""
            SELECT t FROM ChatThread t
            JOIN FETCH t.gig g
            JOIN FETCH g.client c
            JOIN FETCH t.freelancer f
            WHERE c.id = :userId OR f.id = :userId
            ORDER BY t.updatedAt DESC
            """)
    List<ChatThread> findForUser(@Param("userId") Long userId);
}
