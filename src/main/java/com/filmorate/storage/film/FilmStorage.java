package com.filmorate.storage.film;

import com.filmorate.model.Film;

import java.util.Collection;
import java.util.List;
import java.util.Optional;


public interface FilmStorage {
    Film create(Film film);

    Film update(Film film);

    void delete(Long id);

    Collection<Film> findAll();

    List<Film> getPopular(int count);

    Optional<Film> findById(Long id);
}
