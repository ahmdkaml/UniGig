package com.unigig.backend.repository;

import com.unigig.backend.entity.ChatThread;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
}
