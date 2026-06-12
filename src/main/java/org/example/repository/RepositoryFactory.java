package org.example.repository;

import org.example.repository.impl.DatabaseUserRepository;
import org.example.repository.impl.FileUserRepository;
import org.example.repository.impl.JsonUserRepository;

public class RepositoryFactory {

    public enum PersistenceType { FILE, JSON, DATABASE }

    private static final String DATA_DIR = "data/";

    public static UserRepository create(PersistenceType type) {
        return switch (type) {
            case FILE     -> new FileUserRepository(DATA_DIR + "users.dat");
            case JSON     -> new JsonUserRepository(DATA_DIR + "users.json");
            case DATABASE -> new DatabaseUserRepository("./" + DATA_DIR + "users_db");
        };
    }
}
