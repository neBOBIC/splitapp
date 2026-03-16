package com.splitapp.dao;

import com.splitapp.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GroupMemberDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public void addMember(int groupId, int userId) throws SQLException {
        String sql = "INSERT IGNORE INTO group_members(group_id,user_id) VALUES(?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, groupId); ps.setInt(2, userId); ps.executeUpdate();
        }
    }

    public void removeMember(int groupId, int userId) throws SQLException {
        String sql = "DELETE FROM group_members WHERE group_id=? AND user_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, groupId); ps.setInt(2, userId); ps.executeUpdate();
        }
    }

    public boolean isMember(int groupId, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM group_members WHERE group_id=? AND user_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, groupId); ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery(); rs.next();
            return rs.getInt(1) > 0;
        }
    }

    public List<User> getMembers(int groupId) throws SQLException {
        String sql = """
            SELECT u.* FROM users u
            JOIN group_members gm ON u.id = gm.user_id
            WHERE gm.group_id = ?
            ORDER BY gm.joined_at ASC
            """;
        List<User> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                User u = new User();
                u.setId(rs.getInt("id"));
                u.setEmail(rs.getString("email"));
                u.setDisplayName(rs.getString("display_name"));
                list.add(u);
            }
        }
        return list;
    }
}
