package com.teamsync.service;

import com.teamsync.entity.*;
import com.teamsync.repository.ActivityHistoryRepository;
import com.teamsync.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityNotificationService {

    private final ActivityHistoryRepository activityHistoryRepository;
    private final NotificationRepository notificationRepository;

    public ActivityNotificationService(
            ActivityHistoryRepository activityHistoryRepository,
            NotificationRepository notificationRepository) {
        this.activityHistoryRepository = activityHistoryRepository;
        this.notificationRepository = notificationRepository;
    }

    public void recordActivity(User actor, Project project, Task task, String actionType, String action) {
        ActivityHistory history = new ActivityHistory();
        history.setActor(actor);
        history.setProject(project);
        history.setTask(task);
        history.setActionType(actionType);
        history.setAction(action);
        activityHistoryRepository.save(history);
    }

    public void sendNotification(User recipient, Project project, Task task, String type, String message) {
        if (recipient == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setProject(project);
        notification.setTask(task);
        notification.setType(type);
        notification.setMessage(message);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    public void sendApproachingDeadlineIfNeeded(User recipient, Task task) {
        if (recipient == null || task == null || task.getDueDate() == null) {
            return;
        }
        boolean alreadySent = notificationRepository.existsByUserUserIdAndTaskTaskIdAndType(
                recipient.getUserId(), task.getTaskId(), "DEADLINE_APPROACHING");
        if (!alreadySent) {
            sendNotification(
                    recipient,
                    task.getProject(),
                    task,
                    "DEADLINE_APPROACHING",
                    "Deadline approaching for task \"" + task.getTitle() + "\" (due " + task.getDueDate() + ")."
            );
        }
    }
}
