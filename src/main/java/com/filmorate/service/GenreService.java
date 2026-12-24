package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.model.Genre;
import com.filmorate.storage.genre.GenreStorage;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GenreService {
    private final GenreStorage genreStorage;

    public GenreService(GenreStorage genreStorage) {
        this.genreStorage = genreStorage;
    }

    public List<Genre> findAll() {
        return genreStorage.findAll();
    }

    public Genre findById(Integer id) {
        return genreStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Жанр с id = " + id + " не найден"));
    }
}
