package com.splitapp.dao;

import com.splitapp.model.User;

import java.sql.*;

public class UserDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean emailExists(String email) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("SELECT COUNT(*) FROM users WHERE email=?")) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery(); rs.next();
            return rs.getInt(1) > 0;
        }
    }

    public void create(String email, String hash, String displayName) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement(
                "INSERT INTO users(email,password_hash,display_name) VALUES(?,?,?)")) {
            ps.setString(1, email); ps.setString(2, hash); ps.setString(3, displayName);
            ps.executeUpdate();
        }
    }

    public User findByEmail(String email) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM users WHERE email=?")) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }

    public User findById(int id) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM users WHERE id=?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setDisplayName(rs.getString("display_name"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) u.setCreatedAt(ts.toLocalDateTime());
        return u;
    }
}
