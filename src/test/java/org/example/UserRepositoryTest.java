package org.example;

import org.example.model.User;
import org.example.repository.UserRepository;
import org.example.repository.impl.DatabaseUserRepository;
import org.example.repository.impl.FileUserRepository;
import org.example.repository.impl.JsonUserRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryTest {

    private static final Path TMP = Path.of("build/test-data");
    private static final AtomicInteger DB_COUNTER = new AtomicInteger();

    @BeforeAll
    static void setup() throws IOException {
        Files.createDirectories(TMP);
    }

    static Stream<UserRepository> repositories() throws IOException {
        // 각 테스트 호출마다 격리된 저장소 인스턴스를 생성한다.
        int seq = DB_COUNTER.getAndIncrement();
        Path datFile  = Files.createTempFile(TMP, "users_" + seq + "_", ".dat");
        Path jsonFile = Files.createTempFile(TMP, "users_" + seq + "_", ".json");
        Files.delete(datFile);   // FileUserRepository가 없는 파일도 처리하므로 삭제
        Files.delete(jsonFile);
        return Stream.of(
            new FileUserRepository(datFile.toString()),
            new JsonUserRepository(jsonFile.toString()),
            new DatabaseUserRepository("mem:users_test_" + seq)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void save_and_findById(UserRepository repo) {
        User saved = repo.save(new User(null, "Alice", "alice@test.com"));

        assertNotNull(saved.getId());
        Optional<User> found = repo.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Alice", found.get().getName());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void findAll_returns_all_saved(UserRepository repo) {
        repo.save(new User(null, "A", "a@test.com"));
        repo.save(new User(null, "B", "b@test.com"));

        assertTrue(repo.findAll().size() >= 2);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void update_changes_email(UserRepository repo) {
        User saved = repo.save(new User(null, "Carol", "old@test.com"));
        saved.setEmail("new@test.com");
        repo.update(saved);

        String email = repo.findById(saved.getId()).orElseThrow().getEmail();
        assertEquals("new@test.com", email);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void delete_removes_user(UserRepository repo) {
        User saved = repo.save(new User(null, "Dave", "dave@test.com"));
        repo.deleteById(saved.getId());

        assertTrue(repo.findById(saved.getId()).isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void update_nonexistent_throws(UserRepository repo) {
        User ghost = new User(99999L, "Ghost", "ghost@test.com");
        assertThrows(NoSuchElementException.class, () -> repo.update(ghost));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repositories")
    void delete_nonexistent_throws(UserRepository repo) {
        assertThrows(NoSuchElementException.class, () -> repo.deleteById(99999L));
    }
}
