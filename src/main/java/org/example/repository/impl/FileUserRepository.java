package org.example.repository.impl;

import org.example.model.User;
import org.example.repository.UserRepository;

import java.io.*;
import java.util.*;

/**
 * Java 직렬화(ObjectOutputStream)를 이용한 파일 기반 저장소.
 * 전체 리스트를 Map<Long, User> 형태로 단일 .dat 파일에 직렬화한다.
 */
public class FileUserRepository implements UserRepository {

    private final String filePath;
    private long nextId = 1L;

    public FileUserRepository(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public User save(User user) {
        Map<Long, User> store = load();
        if (user.getId() == null) {
            user.setId(nextId++);
        } else if (user.getId() >= nextId) {
            nextId = user.getId() + 1;
        }
        store.put(user.getId(), user);
        persist(store);
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(load().get(id));
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(load().values());
    }

    @Override
    public User update(User user) {
        Map<Long, User> store = load();
        if (!store.containsKey(user.getId())) {
            throw new NoSuchElementException("User not found: " + user.getId());
        }
        store.put(user.getId(), user);
        persist(store);
        return user;
    }

    @Override
    public void deleteById(Long id) {
        Map<Long, User> store = load();
        if (store.remove(id) == null) {
            throw new NoSuchElementException("User not found: " + id);
        }
        persist(store);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, User> load() {
        File file = new File(filePath);
        if (!file.exists()) return new LinkedHashMap<>();
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (Map<Long, User>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("파일 읽기 실패: " + filePath, e);
        }
    }

    private void persist(Map<Long, User> store) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath))) {
            oos.writeObject(store);
        } catch (IOException e) {
            throw new RuntimeException("파일 쓰기 실패: " + filePath, e);
        }
    }
}
