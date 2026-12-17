
package com.fintrack.fintrack_web;

import java.sql.Timestamp;
import java.util.List;
import java.util.TimeZone;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final JdbcTemplate jdbcTemplate;

    public NotificationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;

        // Temporary time diagnostics
        System.out.println("================================");
        System.out.println("JAVA LOCAL TIME: " +
                java.time.LocalDateTime.now());

        System.out.println("JAVA INDIA TIME: " +
                java.time.ZonedDateTime.now(
                        java.time.ZoneId.of("Asia/Kolkata")));

        System.out.println("JAVA DEFAULT TIMEZONE: " +
                TimeZone.getDefault().getID());
        System.out.println("================================");
    }

    // Get all notifications for a user
    public List<Notification> getAllNotifications(int userId) {

        String sql = """
                SELECT *
                FROM notifications
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Notification notification = new Notification();

            notification.setNotificationId(
                    rs.getInt("notification_id"));

            notification.setTitle(
                    rs.getString("title"));

            notification.setMessage(
                    rs.getString("message"));

            notification.setNotificationType(
                    rs.getString("notification_type"));

            notification.setRead(
                    rs.getBoolean("is_read"));

            Timestamp timestamp = rs.getTimestamp("created_at");

            if (timestamp != null) {
                System.out.println("DB Timestamp: " + timestamp);

                notification.setCreatedAt(
                        timestamp.toLocalDateTime());

                System.out.println("Java Timestamp: " +
                        notification.getCreatedAt());
            }

            return notification;

        }, userId);
    }

    // Get unread notification count
    public int getUnreadCount(int userId) {

        String sql = """
                SELECT COUNT(*)
                FROM notifications
                WHERE user_id = ?
                AND is_read = FALSE
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                userId
        );

        return count == null ? 0 : count;
    }

    // Add notification
    public void addNotification(
            int userId,
            String title,
            String message,
            String notificationType) {

        String sql = """
                INSERT INTO notifications
                (user_id, title, message, notification_type, is_read)
                VALUES (?, ?, ?, ?, FALSE)
                """;

        jdbcTemplate.update(
                sql,
                userId,
                title,
                message,
                notificationType
        );
    }

    // Add notification only once
    public void addNotificationOnce(
            int userId,
            String notificationKey,
            String title,
            String message,
            String notificationType) {

        String sql = """
                INSERT INTO notifications
                (user_id, notification_key, title, message,
                 notification_type, is_read)
                VALUES (?, ?, ?, ?, ?, FALSE)
                ON DUPLICATE KEY UPDATE
                notification_id = notification_id
                """;

        jdbcTemplate.update(
                sql,
                userId,
                notificationKey,
                title,
                message,
                notificationType
        );
    }

    // Mark one notification as read
    public int markAsRead(int notificationId, int userId) {

        String sql = """
                UPDATE notifications
                SET is_read = TRUE
                WHERE notification_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                notificationId,
                userId
        );
    }

    // Mark all notifications as read
    public void markAllAsRead(int userId) {

        String sql = """
                UPDATE notifications
                SET is_read = TRUE
                WHERE user_id = ?
                AND is_read = FALSE
                """;

        jdbcTemplate.update(sql, userId);
    }

    // Delete one notification
    public void deleteNotification(
            int notificationId,
            int userId) {

        String sql = """
                DELETE FROM notifications
                WHERE notification_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(
                sql,
                notificationId,
                userId
        );
    }

    // Delete all notifications
    public void deleteAllNotifications(int userId) {

        String sql = """
                DELETE FROM notifications
                WHERE user_id = ?
                """;

        jdbcTemplate.update(sql, userId);
    }
}
