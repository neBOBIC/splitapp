package com.splitapp.dao;

import com.splitapp.model.Group;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GroupDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public int create(Group g) throws SQLException {
        String sql = "INSERT INTO `groups`(name,description,creator_id,invite_code) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, g.getName());
            ps.setString(2, g.getDescription());
            ps.setInt(3, g.getCreatorId());
            ps.setString(4, g.getInviteCode());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        }
        return -1;
    }

    public void update(Group g) throws SQLException {
        String sql = "UPDATE `groups` SET name=?,description=? WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, g.getName()); ps.setString(2, g.getDescription()); ps.setInt(3, g.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int groupId) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM `groups` WHERE id=?")) {
            ps.setInt(1, groupId); ps.executeUpdate();
        }
    }

    public Group findById(int id) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM `groups` WHERE id=?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }

    public Group findByInviteCode(String code) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM `groups` WHERE invite_code=?")) {
            ps.setString(1, code);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return map(rs);
        }
        return null;
    }

    /** All groups where the given user is a member */
    public List<Group> findByUser(int userId) throws SQLException {
        String sql = """
            SELECT g.* FROM `groups` g
            JOIN group_members gm ON g.id = gm.group_id
            WHERE gm.user_id = ?
            ORDER BY g.created_at DESC
            """;
        List<Group> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private Group map(ResultSet rs) throws SQLException {
        Group g = new Group();
        g.setId(rs.getInt("id"));
        g.setName(rs.getString("name"));
        g.setDescription(rs.getString("description"));
        g.setCreatorId(rs.getInt("creator_id"));
        g.setInviteCode(rs.getString("invite_code"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) g.setCreatedAt(ts.toLocalDateTime());
        return g;
    }
}
