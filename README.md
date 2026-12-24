# 🎬 Filmorate

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![H2](https://img.shields.io/badge/DB-H2-blue)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven)
![Tests](https://img.shields.io/badge/tests-50%20passed-brightgreen)
![Postman](https://img.shields.io/badge/Postman-169%20checks-FF6C37?logo=postman&logoColor=white)

**Filmorate** (от англ. *film* — «фильм» и *rate* — «оценивать») — REST-бэкенд сервиса для оценки фильмов.
Пользователи добавляют друг друга в друзья, ставят фильмам лайки и получают топ популярных фильмов.
У каждого фильма есть возрастной рейтинг MPA и набор жанров.

Данные хранятся в реляционной базе **H2**, доступ к ним реализован через **Spring JDBC** (`JdbcTemplate`) без ORM.

---

## 📑 Содержание

- [Возможности](#-возможности)
- [Технологии](#-технологии)
- [Быстрый старт](#-быстрый-старт)
- [Архитектура](#-архитектура)
- [Схема базы данных](#-схема-базы-данных)
- [API](#-api)
- [Бизнес-правила](#-бизнес-правила)
- [Валидация](#-валидация)
- [Обработка ошибок](#-обработка-ошибок)
- [Тестирование](#-тестирование)
- [Структура проекта](#-структура-проекта)

---

## ✨ Возможности

- CRUD для фильмов и пользователей
- Возрастные рейтинги **MPA** и **жанры** фильмов как справочники
- **Односторонняя дружба**, список друзей и общие друзья
- **Лайки** фильмам и топ популярных фильмов
- Валидация входных данных и единый формат ошибок
- Данные сохраняются между перезапусками приложения

---

## 🛠 Технологии

| Назначение | Технология |
|---|---|
| Язык | Java 21 |
| Фреймворк | Spring Boot 4 (Web MVC) |
| База данных | H2 (файл — в работе, in-memory — в тестах) |
| Доступ к данным | Spring JDBC: `JdbcTemplate`, `RowMapper`, `KeyHolder` |
| Сборка | Maven (Maven Wrapper) |
| Библиотеки | Lombok, SLF4J |
| Тесты | JUnit 5, Spring Boot Test |
| Проверка API | Postman |

---

## 🚀 Быстрый старт

Требуется **JDK 21+**. Maven ставить не нужно — в проекте есть Maven Wrapper.

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

Или из IntelliJ IDEA: запустить класс `FilmorateApplication`.

Приложение стартует на `http://localhost:8080`.

**База данных** создаётся автоматически при первом запуске в файле `./db/filmorate.mv.db`:

- `schema.sql` создаёт таблицы (`CREATE TABLE IF NOT EXISTS`);
- `data.sql` заполняет справочники MPA и жанров (`MERGE`, поэтому повторный запуск не создаёт дублей).

Чтобы начать с чистой базы, остановите приложение и удалите папку `db/`.

Проверка, что всё работает:

```bash
curl http://localhost:8080/mpa
```

---

## 🏗 Архитектура

```mermaid
flowchart LR
    Client([HTTP-клиент]) --> Controller
    Controller --> Service
    Service --> Storage
    Storage --> DB[(H2)]
```

| Слой | Классы | Ответственность |
|---|---|---|
| **Controller** | `FilmController`, `UserController`, `GenreController`, `MpaController` | принимает HTTP-запросы и отдаёт ответы, логики не содержит |
| **Service** | `FilmService`, `UserService`, `GenreService`, `MpaService` | валидация, бизнес-правила, проверка существования связанных объектов, транзакции, логирование |
| **Storage** | интерфейсы `FilmStorage`, `UserStorage`, `LikeStorage`, `FriendStorage`, `GenreStorage`, `MpaStorage` и их реализации `*DbStorage` | SQL-запросы через `JdbcTemplate` |
| **DAO** | `FilmRowMapper`, `UserRowMapper`, `GenreRowMapper`, `MpaRowMapper` | преобразование строк `ResultSet` в модели |

Сервисы работают с **интерфейсами** хранилищ, а реализации внедряются через конструктор с `@Qualifier`.
Благодаря этому переход с хранения в памяти на базу данных почти не затронул бизнес-логику.

### Технические решения

- **Без частичных записей.** `create` и `update` фильма помечены `@Transactional`, а рейтинг и жанры проверяются *до* записи. Если жанра не существует, фильм не сохраняется.
- **Идемпотентность.** Лайк и заявка в друзья записываются через `MERGE`, поэтому повторный запрос не создаёт дубль и не падает.
- **Целостность на уровне БД.** Составные первичные ключи (`likes`, `friendships`, `film_genres`), внешние ключи с `ON DELETE CASCADE` и `CHECK (user_id <> friend_id)`.
- **Популярные фильмы** сортируются в SQL одним запросом по количеству лайков, без загрузки всех лайков в память.
- **Тестовая база изолирована.** Тесты работают с H2 в памяти, а каждый тест откатывается через `@Transactional`.

---

## 🗄 Схема базы данных

```mermaid
erDiagram
    MPA ||--o{ FILMS : "рейтинг"
    FILMS ||--o{ FILM_GENRES : "жанры фильма"
    GENRES ||--o{ FILM_GENRES : "фильмы жанра"
    FILMS ||--o{ LIKES : "получает"
    USERS ||--o{ LIKES : "ставит"
    USERS ||--o{ FRIENDSHIPS : "отправляет заявку"
    USERS ||--o{ FRIENDSHIPS : "получает заявку"

    MPA {
        int id PK
        varchar name "G, PG, PG-13, R, NC-17"
    }
    GENRES {
        int id PK
        varchar name "Комедия, Драма, ..."
    }
    FILMS {
        bigint id PK
        varchar name
        varchar description "до 200 символов"
        date release_date
        int duration "минуты"
        int mpa_id FK
    }
    FILM_GENRES {
        bigint film_id PK, FK
        int genre_id PK, FK
    }
    USERS {
        bigint id PK
        varchar email
        varchar login
        varchar name
        date birthday
    }
    LIKES {
        bigint film_id PK, FK
        bigint user_id PK, FK
    }
    FRIENDSHIPS {
        bigint user_id PK, FK
        bigint friend_id PK, FK
        boolean confirmed
    }
```

| Таблица | Назначение |
|---|---|
| `mpa` | справочник возрастных рейтингов |
| `genres` | справочник жанров |
| `films` | фильмы; у фильма один рейтинг MPA |
| `film_genres` | связь «многие ко многим» между фильмами и жанрами |
| `users` | пользователи (`user` — зарезервированное слово в H2, поэтому `users`) |
| `likes` | лайки; составной ключ не даёт лайкнуть фильм дважды |
| `friendships` | одна строка — односторонняя связь `user_id → friend_id`; поле `confirmed` отмечает подтверждённую дружбу |

<details>
<summary>Примеры SQL-запросов</summary>

Топ-10 популярных фильмов:

```sql
SELECT f.*, m.name AS mpa_name
FROM films f
LEFT JOIN mpa m ON f.mpa_id = m.id
ORDER BY (SELECT COUNT(*) FROM likes l WHERE l.film_id = f.id) DESC
LIMIT 10;
```

Общие друзья пользователей 1 и 2:

```sql
SELECT *
FROM users
WHERE id IN (SELECT friend_id FROM friendships WHERE user_id = 1)
  AND id IN (SELECT friend_id FROM friendships WHERE user_id = 2)
ORDER BY id;
```

Жанры фильма:

```sql
SELECT g.id, g.name
FROM film_genres fg
JOIN genres g ON fg.genre_id = g.id
WHERE fg.film_id = 1
ORDER BY g.id;
```
</details>

---

## 📡 API

### Фильмы — `/films`

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/films` | Добавить фильм |
| `PUT` | `/films` | Обновить фильм (по `id` в теле) |
| `GET` | `/films` | Все фильмы |
| `GET` | `/films/{id}` | Фильм по `id` |
| `PUT` | `/films/{id}/like/{userId}` | Пользователь ставит лайк фильму |
| `DELETE` | `/films/{id}/like/{userId}` | Пользователь убирает лайк |
| `GET` | `/films/popular?count={count}` | Топ `count` фильмов по числу лайков (по умолчанию 10) |

<details>
<summary>Пример: создание фильма</summary>

Клиент передаёт только `id` рейтинга и жанров, а названия подставляет сервер.
Повторяющиеся жанры отбрасываются, оставшиеся сортируются по `id`.

```http
POST /films
Content-Type: application/json

{
  "name": "Бен 10: Секрет Омнитрикса",
  "description": "Полнометражный мультфильм",
  "releaseDate": "2009-08-09",
  "duration": 69,
  "mpa": { "id": 1 },
  "genres": [{ "id": 3 }, { "id": 1 }, { "id": 3 }]
}
```

```json
{
  "id": 1,
  "name": "Бен 10: Секрет Омнитрикса",
  "description": "Полнометражный мультфильм",
  "releaseDate": "2009-08-09",
  "duration": 69,
  "mpa": { "id": 1, "name": "G" },
  "genres": [
    { "id": 1, "name": "Комедия" },
    { "id": 3, "name": "Мультфильм" }
  ]
}
```
</details>

### Пользователи — `/users`

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/users` | Создать пользователя |
| `PUT` | `/users` | Обновить пользователя (по `id` в теле) |
| `GET` | `/users` | Все пользователи |
| `GET` | `/users/{id}` | Пользователь по `id` |
| `PUT` | `/users/{id}/friends/{friendId}` | Добавить `friendId` в друзья к `id` |
| `DELETE` | `/users/{id}/friends/{friendId}` | Удалить из друзей |
| `GET` | `/users/{id}/friends` | Список друзей пользователя |
| `GET` | `/users/{id}/friends/common/{otherId}` | Общие друзья двух пользователей |

<details>
<summary>Пример: создание пользователя</summary>

```http
POST /users
Content-Type: application/json

{
  "email": "user@mail.ru",
  "login": "ben10",
  "birthday": "2000-01-01"
}
```

```json
{
  "id": 1,
  "email": "user@mail.ru",
  "login": "ben10",
  "name": "ben10",
  "birthday": "2000-01-01"
}
```

Имя не передано, поэтому вместо него подставлен логин.
</details>

### Жанры — `/genres`

| Метод | Путь | Описание |
|---|---|---|
| `GET` | `/genres` | Все жанры, по возрастанию `id` |
| `GET` | `/genres/{id}` | Жанр по `id` |

| id | Жанр |
|---|---|
| 1 | Комедия |
| 2 | Драма |
| 3 | Мультфильм |
| 4 | Триллер |
| 5 | Документальный |
| 6 | Боевик |

### Рейтинги MPA — `/mpa`

| Метод | Путь | Описание |
|---|---|---|
| `GET` | `/mpa` | Все рейтинги, по возрастанию `id` |
| `GET` | `/mpa/{id}` | Рейтинг по `id` |

| id | Рейтинг | Значение |
|---|---|---|
| 1 | G | нет возрастных ограничений |
| 2 | PG | детям рекомендуется смотреть с родителями |
| 3 | PG-13 | детям до 13 лет просмотр не желателен |
| 4 | R | лицам до 17 лет — только в присутствии взрослого |
| 5 | NC-17 | лицам до 18 лет просмотр запрещён |

---

## 📋 Бизнес-правила

**Дружба**

- Дружба **односторонняя**: если пользователь 1 добавил в друзья пользователя 2, то 2 появляется в списке друзей 1, но не наоборот.
- Нельзя добавить в друзья самого себя (`400`).
- Повторное добавление не создаёт дубль; удаление того, кого нет в друзьях, не считается ошибкой.

**Лайки и популярное**

- Один пользователь может поставить фильму **только один** лайк — повторный не учитывается.
- Популярные фильмы сортируются по количеству лайков по убыванию; `count` должен быть положительным.

**Жанры и рейтинг**

- Жанры фильма возвращаются без повторов, по возрастанию `id`; если жанров нет — пустой массив `[]`.
- При обновлении фильма список жанров **заменяется** целиком.
- Несуществующий рейтинг или жанр → `404`, фильм при этом не сохраняется.

**Сохранность связей**

- Друзья и лайки хранятся в отдельных таблицах, поэтому не теряются при `PUT` пользователя или фильма.

---

## ✅ Валидация

### Фильм

| Поле | Правило |
|---|---|
| `name` | не может быть пустым |
| `description` | не длиннее 200 символов |
| `releaseDate` | не раньше 28 декабря 1895 года (первый киносеанс) |
| `duration` | положительное число (минуты) |
| `mpa`, `genres` | должны существовать в справочниках |

### Пользователь

| Поле | Правило |
|---|---|
| `email` | не может быть пустым, должен содержать `@` |
| `login` | не может быть пустым и содержать пробелы |
| `name` | может быть пустым — тогда используется `login` |
| `birthday` | не может быть в будущем |

---

## ⚠️ Обработка ошибок

Ошибки обрабатываются централизованно (`@RestControllerAdvice`) и возвращаются в едином формате:

```json
{ "message": "Фильм с id = 99 не найден" }
```

| Ситуация | HTTP-код |
|---|---|
| Данные не прошли валидацию, `count <= 0`, добавление в друзья самого себя | `400 Bad Request` |
| Битый JSON, текст вместо числа в пути или параметре | `400 Bad Request` |
| Фильм, пользователь, рейтинг MPA или жанр не найден; неизвестный URL | `404 Not Found` |
| Метод не поддерживается для этого пути | `405 Method Not Allowed` |
| Неподдерживаемый `Content-Type` | `415 Unsupported Media Type` |
| Любая другая непредвиденная ошибка | `500 Internal Server Error` |

При ошибке `500` клиент получает только общее сообщение, а подробности и стектрейс пишутся в лог.

---

## 🧪 Тестирование

```bash
./mvnw clean test
```

**50 тестов** (JUnit 5 + Spring Boot Test). Тесты поднимают полный контекст Spring с H2 в памяти,
каждый тест выполняется в транзакции и откатывается — тесты не влияют друг на друга.

| Класс | Тестов | Что проверяет |
|---|---|---|
| `FilmControllerTest` | 11 | валидация фильма на граничных значениях: название `null`/пустое/из пробелов, описание 200/201 символ, дата релиза 28/27.12.1895, продолжительность 1/0, обновление несуществующего фильма |
| `UserControllerTest` | 9 | валидация пользователя: email без `@` или пустой, логин пустой или с пробелом, день рождения сегодня/завтра, пустое имя → логин, обновление несуществующего пользователя |
| `FilmServiceTest` | 14 | лайки (добавление, повтор, снятие, сохранность после обновления), порядок и лимит популярных, `count <= 0`, название MPA в ответе, удаление дублей и сортировка жанров, замена жанров при обновлении, `404` и отсутствие частичной записи для несуществующих MPA/жанра |
| `UserServiceTest` | 9 | односторонняя дружба, удаление друга, список друзей, общие друзья (в том числе пустой список), сохранность друзей после обновления, запрет дружбы с собой |
| `GenreServiceTest` | 3 | список жанров, жанр по `id`, `404` для несуществующего |
| `MpaServiceTest` | 3 | список рейтингов, рейтинг по `id`, `404` для несуществующего |
| `FilmorateApplicationTests` | 1 | контекст Spring собирается, `schema.sql` и `data.sql` применяются |

### Postman

Коллекция [`postman.json`](postman.json) — **103 запроса и 169 проверок** на все эндпоинты, включая ошибочные сценарии.

1. Запустите приложение на порту `8080`.
2. Импортируйте `postman.json` в Postman.
3. На коллекции выберите **Run collection**.

Или из консоли через [Newman](https://github.com/postmanlabs/newman):

```bash
npx newman run postman.json
```

---

## 📁 Структура проекта

```
src
├── main
│   ├── java/com/filmorate
│   │   ├── FilmorateApplication.java     точка входа
│   │   ├── controller                    REST-контроллеры: фильмы, пользователи, жанры, MPA
│   │   ├── service                       бизнес-логика и валидация
│   │   ├── storage
│   │   │   ├── film                      FilmStorage, FilmDbStorage
│   │   │   ├── user                      UserStorage, UserDbStorage
│   │   │   ├── like                      LikeStorage, LikeDbStorage
│   │   │   ├── friend                    FriendStorage, FriendDbStorage
│   │   │   ├── genre                     GenreStorage, GenreDbStorage
│   │   │   └── mpa                       MpaStorage, MpaDbStorage
│   │   ├── dao                           RowMapper-ы для моделей
│   │   ├── exception                     исключения и глобальный обработчик ошибок
│   │   └── model                         Film, User, Genre, Mpa
│   └── resources
│       ├── application.properties        подключение к H2 (файл ./db/filmorate)
│       ├── schema.sql                    создание таблиц
│       └── data.sql                      справочники MPA и жанров
└── test
    ├── java/com/filmorate
    │   ├── controller                    тесты валидации
    │   └── service                       тесты сервисов: друзья, лайки, жанры, MPA
    └── resources
        └── application.properties        H2 в памяти для тестов
```

---

## 👤 Автор

**Adilbi** — проект выполнен в рамках курса «Java-разработчик».
