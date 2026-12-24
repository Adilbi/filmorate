package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.model.Mpa;
import com.filmorate.storage.mpa.MpaStorage;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MpaService {
    private final MpaStorage mpaStorage;

    public MpaService(MpaStorage mpaStorage) {
        this.mpaStorage = mpaStorage;
    }

    public List<Mpa> findAll() {
        return mpaStorage.findAll();
    }

    public Mpa findById(Integer id) {
        return mpaStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Рейтинг MPA с id = " + id + " не найден"));
    }

}
