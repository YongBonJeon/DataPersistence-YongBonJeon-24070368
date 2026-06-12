package org.example;

import org.example.model.User;
import org.example.repository.RepositoryFactory;
import org.example.repository.RepositoryFactory.PersistenceType;
import org.example.repository.UserRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;

public class Main {

    public static void main(String[] args) throws Exception {
        resetDataDir();

        for (PersistenceType type : PersistenceType.values()) {
            System.out.println("\n========== " + type + " ==========");
            demo(RepositoryFactory.create(type));
        }
    }

    private static void resetDataDir() throws IOException {
        Path data = Path.of("data");
        if (Files.exists(data)) {
            Files.walk(data)
                 .sorted(Comparator.reverseOrder())
                 .forEach(p -> { try { Files.delete(p); } catch (IOException ignored) {} });
        }
        Files.createDirectories(data);
    }

    private static void demo(UserRepository repo) {
        // CREATE
        User u1 = repo.save(new User(null, "Alice", "alice@example.com"));
        User u2 = repo.save(new User(null, "Bob",   "bob@example.com"));
        System.out.println("[CREATE] " + u1);
        System.out.println("[CREATE] " + u2);

        // READ ALL
        System.out.println("[READ ALL] " + repo.findAll());

        // READ BY ID
        repo.findById(u1.getId()).ifPresent(u -> System.out.println("[READ  id=" + u1.getId() + "] " + u));

        // UPDATE
        u1.setEmail("alice.new@example.com");
        User updated = repo.update(u1);
        System.out.println("[UPDATE] " + updated);

        // DELETE
        repo.deleteById(u2.getId());
        System.out.println("[DELETE id=" + u2.getId() + "] remaining: " + repo.findAll());
    }
}
