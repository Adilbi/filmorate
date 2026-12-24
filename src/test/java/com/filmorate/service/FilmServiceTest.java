package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.exception.ValidationException;
import com.filmorate.model.Film;
import com.filmorate.model.Genre;
import com.filmorate.model.Mpa;
import com.filmorate.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Transactional
@SpringBootTest
class FilmServiceTest {
    @Autowired
    private UserService userService;
    @Autowired
    private FilmService filmService;


    private User createUser(String login) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(login + "@gmail.com");
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return userService.create(user);
    }

    private Film createFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Description");
        film.setReleaseDate(LocalDate.of(1896, 11, 1));
        film.setDuration(120);
        return filmService.create(film);
    }

    private Film createFilm(String name, Integer mpaId, Integer... genreIds) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("desc " + name);
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120);
        film.setMpa(new Mpa(mpaId, null));

        List<Genre> genres = new ArrayList<>();
        for (Integer id : genreIds) {
            genres.add(new Genre(id, null));
        }
        film.setGenres(genres);

        return filmService.create(film);
    }

    @Test
    void shouldAddLike() {
        Film other = createFilm("Other");
        Film film = createFilm("A");
        User user = createUser("adilbi");
        filmService.addLike(film.getId(), user.getId());
        List<Film> popular = filmService.getPopular(10);
        assertEquals(film.getId(), popular.get(0).getId());
    }

    @Test
    void shouldNotDuplicateLike() {
        Film a = createFilm("A");
        Film b = createFilm("B");
        User u1 = createUser("adilbi");
        User u2 = createUser("kamila");
        filmService.addLike(a.getId(), u1.getId());
        filmService.addLike(a.getId(), u1.getId());
        filmService.addLike(b.getId(), u1.getId());
        filmService.addLike(b.getId(), u2.getId());
        List<Film> popular = filmService.getPopular(10);
        assertEquals(b.getId(), popular.get(0).getId());

    }

    @Test
    void shouldRemoveLike() {
        Film a = createFilm("A");
        Film b = createFilm("B");
        User u1 = createUser("adilbi");
        User u2 = createUser("kamila");
        filmService.addLike(a.getId(), u1.getId());
        filmService.removeLike(a.getId(), u1.getId());
        filmService.addLike(b.getId(), u1.getId());
        List<Film> popular = filmService.getPopular(10);
        assertEquals(b.getId(), popular.get(0).getId());
    }

    @Test
    void shouldReturnPopularInOrder() {
        Film film = createFilm("A");
        User user = createUser("adilbi");
        Film film2 = createFilm("B");
        User user2 = createUser("kamila");
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film2.getId(), user2.getId());
        filmService.addLike(film2.getId(), user.getId());
        List<Film> popular = filmService.getPopular(10);
        assertEquals(film2.getId(), popular.get(0).getId());
        assertEquals(film.getId(), popular.get(1).getId());
    }

    @Test
    void shouldLimitPopularByCount() {
        Film film = createFilm("A");
        Film film2 = createFilm("B");
        Film film3 = createFilm("C");
        assertEquals(2, filmService.getPopular(2).size());

    }

    @Test
    void shouldKeepLikesAfterUpdate() {
        createFilm("Other");
        Film a = createFilm("A");
        User u1 = createUser("adilbi");
        filmService.addLike(a.getId(), u1.getId());
        Film updated = new Film();
        updated.setName("Updated");
        updated.setDescription("Description new");
        updated.setReleaseDate(LocalDate.of(1896, 11, 1));
        updated.setDuration(120);
        updated.setId(a.getId());
        filmService.update(updated);
        Film saved = filmService.findById(a.getId());
        assertEquals("Updated", saved.getName());
        assertEquals(a.getId(), filmService.getPopular(1).get(0).getId());
    }

    @Test
    void shouldThrowWhenLikeByUnknownUser() {
        Film film = createFilm("A");
        assertThrows(NotFoundException.class, () -> filmService.addLike(film.getId(), 99L));
    }

    @Test
    void shouldThrowWhenLikeUnknownFilm() {
        User user = createUser("adilbi");
        assertThrows(NotFoundException.class, () -> filmService.addLike(99L, user.getId()));
    }

    @Test
    void shouldFillMpaNameOnCreate() {
        Film film = createFilm("A", 3);
        assertEquals("PG-13", film.getMpa().getName());
    }

    @Test
    void shouldRemoveDuplicateGenresAndSort() {
        Film film = createFilm("A", 1, 3, 1, 3);
        List<Integer> ids = film.getGenres().stream().map(Genre::getId).toList();
        assertEquals(List.of(1, 3), ids);
        assertEquals("Комедия", film.getGenres().get(0).getName());
    }

    @Test
    void shouldReplaceGenresOnUpdate() {
        Film film = createFilm("A", 1, 1, 2);

        Film updated = new Film();
        updated.setId(film.getId());
        updated.setName("A");
        updated.setDescription("desc A");
        updated.setReleaseDate(LocalDate.of(2000, 1, 1));
        updated.setDuration(120);
        updated.setMpa(new Mpa(1, null));
        updated.setGenres(new ArrayList<>(List.of(new Genre(5, null))));
        filmService.update(updated);

        List<Integer> ids = filmService.findById(film.getId()).getGenres().stream()
                .map(Genre::getId)
                .toList();
        assertEquals(List.of(5), ids);
    }

    @Test
    void shouldThrowWhenMpaNotFound() {
        assertThrows(NotFoundException.class, () -> createFilm("A", 999));
    }

    @Test
    void shouldNotSaveFilmWhenGenreNotFound() {
        int before = filmService.findAll().size();
        assertThrows(NotFoundException.class, () -> createFilm("A", 1, 999));
        assertEquals(before, filmService.findAll().size());
    }

    @Test
    void shouldThrowWhenPopularCountNotPositive() {
        assertThrows(ValidationException.class, () -> filmService.getPopular(0));
    }
}
