package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.model.Genre;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class GenreServiceTest {
    @Autowired
    private GenreService genreService;

    @Test
    void shouldReturnAllGenres() {
        List<Genre> all = genreService.findAll();
        assertEquals(6, all.size());
        assertEquals("Комедия", all.get(0).getName());
        assertEquals("Боевик", all.get(5).getName());
    }

    @Test
    void shouldReturnGenreById() {
        assertEquals("Комедия", genreService.findById(1).getName());
    }

    @Test
    void shouldThrowWhenGenreNotFound() {
        assertThrows(NotFoundException.class, () -> genreService.findById(9999));
    }
}
