package com.filmorate.storage.mpa;

import com.filmorate.model.Mpa;

import java.util.List;
import java.util.Optional;


public interface MpaStorage {
    List<Mpa> findAll();

    Optional<Mpa> findById(Integer id);
}
