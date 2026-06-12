package org.example.repository.impl;

import org.example.model.User;
import org.example.repository.UserRepository;

import java.sql.*;
import java.util.*;

/**
 * H2 임베디드 DB를 JDBC로 직접 사용하는 저장소.
 * 파일 모드(./data/users)로 동작하여 재시작 후에도 데이터가 유지된다.
 */
public class DatabaseUserRepository implements UserRepository {

    private final String jdbcUrl;

    public DatabaseUserRepository(String dbPathOrUrl) {
        if (dbPathOrUrl.startsWith("jdbc:")) {
            this.jdbcUrl = dbPathOrUrl;
        } else if (dbPathOrUrl.startsWith("mem:")) {
            // H2 in-memory — DB_CLOSE_DELAY=-1 keeps it alive for the JVM lifetime
            this.jdbcUrl = "jdbc:h2:" + dbPathOrUrl + ";DB_CLOSE_DELAY=-1";
        } else {
            this.jdbcUrl = "jdbc:h2:" + dbPathOrUrl + ";AUTO_SERVER=FALSE";
        }
        initSchema();
    }

    private void initSchema() {
        String ddl = """
                CREATE TABLE IF NOT EXISTS users (
                    id    BIGINT AUTO_INCREMENT PRIMARY KEY,
                    name  VARCHAR(255) NOT NULL,
                    email VARCHAR(255) NOT NULL
                )
                """;
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(ddl);
        } catch (SQLException e) {
            throw new RuntimeException("스키마 초기화 실패", e);
        }
    }

    @Override
    public User save(User user) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) user.setId(keys.getLong(1));
            }
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("저장 실패", e);
        }
    }

    @Override
    public Optional<User> findById(Long id) {
        String sql = "SELECT id, name, email FROM users WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("조회 실패", e);
        }
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT id, name, email FROM users ORDER BY id";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> result = new ArrayList<>();
            while (rs.next()) result.add(mapRow(rs));
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("전체 조회 실패", e);
        }
    }

    @Override
    public User update(User user) {
        String sql = "UPDATE users SET name = ?, email = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setLong(3, user.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) throw new NoSuchElementException("User not found: " + user.getId());
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("수정 실패", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            int affected = ps.executeUpdate();
            if (affected == 0) throw new NoSuchElementException("User not found: " + id);
        } catch (SQLException e) {
            throw new RuntimeException("삭제 실패", e);
        }
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, "sa", "");
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(rs.getLong("id"), rs.getString("name"), rs.getString("email"));
    }
}
