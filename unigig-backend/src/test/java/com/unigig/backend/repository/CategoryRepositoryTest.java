package com.unigig.backend.repository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import com.unigig.backend.entity.Category;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository repo;

    @Test
    void duplicateNameIsRejected() {
        repo.saveAndFlush(Category.builder().name("Unique Test Cat").build());

        assertThrows(DataIntegrityViolationException.class,
                () -> repo.saveAndFlush(Category.builder().name("Unique Test Cat").build()));
    }
}