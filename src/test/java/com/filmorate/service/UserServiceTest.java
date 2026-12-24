package com.filmorate.service;

import com.filmorate.exception.NotFoundException;
import com.filmorate.exception.ValidationException;
import com.filmorate.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    private User createUser(String login) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(login + "@gmail.com");
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return userService.create(user);

    }


    @Test
    void shouldAddFriendOneWay() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");

        userService.addFriend(adilbi.getId(), kamila.getId());

        List<Long> adilbiFriends = userService.getFriends(adilbi.getId()).stream()
                .map(User::getId)
                .toList();
        assertEquals(List.of(kamila.getId()), adilbiFriends);
        assertTrue(userService.getFriends(kamila.getId()).isEmpty());
    }

    @Test
    void shouldRemoveFriend() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        userService.addFriend(adilbi.getId(), kamila.getId());
        userService.removeFriend(adilbi.getId(), kamila.getId());
        assertTrue(userService.getFriends(adilbi.getId()).isEmpty());

    }

    @Test
    void shouldReturnFriendsList() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        User dilnaz = createUser("dilnaz");

        userService.addFriend(adilbi.getId(), kamila.getId());
        userService.addFriend(adilbi.getId(), dilnaz.getId());

        List<User> friends = userService.getFriends(adilbi.getId());
        assertEquals(2, friends.size(), "У Адилби должно быть ровно 2 друга");

    }

    @Test
    void shouldReturnCommonFriends() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        User dilnaz = createUser("dilnaz");

        userService.addFriend(adilbi.getId(), kamila.getId());
        userService.addFriend(dilnaz.getId(), kamila.getId());

        List<User> commonFriends = userService.getCommonFriends(adilbi.getId(), dilnaz.getId());

        assertEquals(1, commonFriends.size());
        assertEquals(kamila.getId(), commonFriends.get(0).getId());
    }

    @Test
    void shouldKeepFriendsAfterUpdate() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        userService.addFriend(adilbi.getId(), kamila.getId());
        User update = new User();
        update.setId(adilbi.getId());
        update.setEmail("adilbi@gmail.com");
        update.setLogin("adilbi");
        update.setName("adilbi new");
        update.setBirthday(LocalDate.of(2000, 1, 1));

        userService.update(update);
        User saved = userService.findById(adilbi.getId());
        List<Long> adilbiFriends = userService.getFriends(adilbi.getId()).stream()
                .map(User::getId)
                .toList();
        assertEquals(List.of(kamila.getId()), adilbiFriends);
        assertEquals("adilbi new", saved.getName());
        assertTrue(userService.getFriends(kamila.getId()).isEmpty());
    }

    @Test
    void shouldThrowWhenFriendNotFound() {
        User adilbi = createUser("adilbi");
        assertThrows(NotFoundException.class, () -> userService.addFriend(adilbi.getId(), 99L));
    }

    @Test
    void shouldThrowWhenAddSelfAsFriend() {
        User adilbi = createUser("adilbi");
        assertThrows(ValidationException.class, () -> userService.addFriend(adilbi.getId(), adilbi.getId()));
    }

    @Test
    void shouldNotThrowWhenRemoveNotFriend() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        assertDoesNotThrow(() -> userService.removeFriend(adilbi.getId(), kamila.getId()));
    }

    @Test
    void shouldReturnEmptyCommonFriends() {
        User adilbi = createUser("adilbi");
        User kamila = createUser("kamila");
        User dilnaz = createUser("dilnaz");
        User aruzhan = createUser("aruzhan");

        userService.addFriend(adilbi.getId(), kamila.getId());
        userService.addFriend(dilnaz.getId(), aruzhan.getId());

        assertTrue(userService.getCommonFriends(adilbi.getId(), dilnaz.getId()).isEmpty());
    }
}
