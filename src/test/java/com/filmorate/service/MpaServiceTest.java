package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.model.Mpa;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class MpaServiceTest {
    @Autowired
    private MpaService mpaService;

    @Test
    void shouldReturnAllMpa() {
        List<Mpa> all = mpaService.findAll();
        assertEquals(5, all.size());
        assertEquals("G", all.get(0).getName());
        assertEquals("NC-17", all.get(4).getName());
    }

    @Test
    void shouldReturnMpaById() {
        assertEquals("PG-13", mpaService.findById(3).getName());
    }

    @Test
    void shouldThrowWhenMpaNotFound() {
        assertThrows(NotFoundException.class, () -> mpaService.findById(9999));
    }
}
