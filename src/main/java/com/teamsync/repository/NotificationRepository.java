package com.teamsync.repository;

import com.teamsync.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserUserIdAndReadFalse(Long userId);
    boolean existsByUserUserIdAndTaskTaskIdAndType(Long userId, Long taskId, String type);
}
