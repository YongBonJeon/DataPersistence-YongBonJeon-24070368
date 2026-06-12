package org.example.repository.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.example.model.User;
import org.example.repository.UserRepository;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Gson을 이용해 JSON 파일에 데이터를 저장하는 저장소.
 * 전체 목록을 JSON 배열로 관리한다.
 */
public class JsonUserRepository implements UserRepository {

    private static final Type USER_LIST_TYPE = new TypeToken<List<User>>() {}.getType();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path filePath;
    private long nextId = 1L;

    public JsonUserRepository(String filePath) {
        this.filePath = Path.of(filePath);
    }

    @Override
    public User save(User user) {
        List<User> users = load();
        if (user.getId() == null) {
            user.setId(nextId++);
        } else if (user.getId() >= nextId) {
            nextId = user.getId() + 1;
        }
        users.add(user);
        persist(users);
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        return load().stream().filter(u -> u.getId().equals(id)).findFirst();
    }

    @Override
    public List<User> findAll() {
        return load();
    }

    @Override
    public User update(User user) {
        List<User> users = load();
        boolean found = false;
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getId().equals(user.getId())) {
                users.set(i, user);
                found = true;
                break;
            }
        }
        if (!found) throw new NoSuchElementException("User not found: " + user.getId());
        persist(users);
        return user;
    }

    @Override
    public void deleteById(Long id) {
        List<User> users = load();
        boolean removed = users.removeIf(u -> u.getId().equals(id));
        if (!removed) throw new NoSuchElementException("User not found: " + id);
        persist(users);
    }

    private List<User> load() {
        if (!Files.exists(filePath)) return new ArrayList<>();
        try {
            String json = Files.readString(filePath, StandardCharsets.UTF_8);
            List<User> users = GSON.fromJson(json, USER_LIST_TYPE);
            if (users == null) return new ArrayList<>();
            users.stream()
                 .map(User::getId)
                 .filter(Objects::nonNull)
                 .max(Long::compareTo)
                 .ifPresent(max -> nextId = max + 1);
            return users;
        } catch (IOException e) {
            throw new RuntimeException("JSON 읽기 실패: " + filePath, e);
        }
    }

    private void persist(List<User> users) {
        try {
            Files.writeString(filePath, GSON.toJson(users), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("JSON 쓰기 실패: " + filePath, e);
        }
    }
}
