package com.splitapp.dao;

import com.splitapp.model.Expense;
import com.splitapp.model.ExpenseParticipant;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public int save(Expense e) throws SQLException {
        String sql = """
            INSERT INTO expenses(group_id,paid_by_user_id,amount,description,category,
                                 expense_date,split_type,created_by)
            VALUES(?,?,?,?,?,?,?,?)
            """;
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getGroupId());
            ps.setInt(2, e.getPaidByUserId());
            ps.setBigDecimal(3, e.getAmount());
            ps.setString(4, e.getDescription());
            ps.setString(5, e.getCategory().name());
            ps.setDate(6, Date.valueOf(e.getExpenseDate()));
            ps.setString(7, e.getSplitType().name());
            ps.setInt(8, e.getCreatedBy());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        }
        return -1;
    }

    public void saveParticipants(int expenseId, List<ExpenseParticipant> participants) throws SQLException {
        String sql = "INSERT INTO expense_participants(expense_id,user_id,share_amount) VALUES(?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (ExpenseParticipant p : participants) {
                ps.setInt(1, expenseId);
                ps.setInt(2, p.getUserId());
                ps.setBigDecimal(3, p.getShareAmount());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void delete(int expenseId) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM expenses WHERE id=?")) {
            ps.setInt(1, expenseId); ps.executeUpdate();
        }
    }

    public List<Expense> findByGroup(int groupId) throws SQLException {
        String sql = """
            SELECT e.*, u.display_name AS payer_name
            FROM expenses e
            JOIN users u ON e.paid_by_user_id = u.id
            WHERE e.group_id = ?
            ORDER BY e.expense_date DESC, e.created_at DESC
            """;
        List<Expense> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        // Load participants for each expense
        for (Expense ex : list) ex.setParticipants(findParticipants(ex.getId()));
        return list;
    }

    public List<ExpenseParticipant> findParticipants(int expenseId) throws SQLException {
        String sql = """
            SELECT ep.*, u.display_name FROM expense_participants ep
            JOIN users u ON ep.user_id = u.id
            WHERE ep.expense_id = ?
            """;
        List<ExpenseParticipant> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, expenseId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                ExpenseParticipant p = new ExpenseParticipant();
                p.setId(rs.getInt("id"));
                p.setExpenseId(expenseId);
                p.setUserId(rs.getInt("user_id"));
                p.setDisplayName(rs.getString("display_name"));
                p.setShareAmount(rs.getBigDecimal("share_amount"));
                list.add(p);
            }
        }
        return list;
    }

    private Expense map(ResultSet rs) throws SQLException {
        Expense e = new Expense();
        e.setId(rs.getInt("id"));
        e.setGroupId(rs.getInt("group_id"));
        e.setPaidByUserId(rs.getInt("paid_by_user_id"));
        e.setPaidByName(rs.getString("payer_name"));
        e.setAmount(rs.getBigDecimal("amount"));
        e.setDescription(rs.getString("description"));
        e.setCategory(Expense.Category.valueOf(rs.getString("category")));
        e.setExpenseDate(rs.getDate("expense_date").toLocalDate());
        e.setSplitType(Expense.SplitType.valueOf(rs.getString("split_type")));
        e.setCreatedBy(rs.getInt("created_by"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) e.setCreatedAt(ts.toLocalDateTime());
        return e;
    }
}
