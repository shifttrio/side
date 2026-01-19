package org.example.db;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class DBHelper {
   private static final String URL = "jdbc:postgresql://nozomi.proxy.rlwy.net:39056/railway";
   private static final String USER = "postgres";
   private static final String PASS = "tfbWXHsohxXQAczniEpmsBAPvBMpubQU";


    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public void saveUser(long chatId, String username, String fullName) {
        String sql = "INSERT INTO users (chat_id, username, full_name) VALUES (?, ?, ?) ON CONFLICT (chat_id) DO NOTHING";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ps.setString(2, username);
            ps.setString(3, fullName);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void updatePhone(long chatId, String phone) {
        String sql = "UPDATE users SET phone_number = ? WHERE chat_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.setLong(2, chatId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Map<String, String> getUserInfo(long chatId) {
        Map<String, String> info = new HashMap<>();
        String sql = "SELECT username, full_name, phone_number FROM users WHERE chat_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                info.put("username", rs.getString("username") != null ? rs.getString("username") : "yo'q");
                info.put("full_name", rs.getString("full_name"));
                info.put("phone", rs.getString("phone_number") != null ? rs.getString("phone_number") : "kiritilmagan");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return info;
    }

    public void saveGeneratedAccount(long chatId, String genUsername, String genPassword) {
        String sql = """
        INSERT INTO accounts 
        (user_chat_id, generated_username, generated_password, status, end_time) 
        VALUES (?, ?, ?, 'approved', CURRENT_TIMESTAMP + INTERVAL '30 days')
        """;

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, chatId);
            ps.setString(2, genUsername);
            ps.setString(3, genPassword);
            ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // YANGI: Username bazada bor-yo'qligini tekshirish
    public boolean isUsernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM accounts WHERE generated_username = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }



}
