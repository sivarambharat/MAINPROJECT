package com.justiceserve.service.impl;

import com.justiceserve.dto.request.NotificationRequest;
import com.justiceserve.dto.response.NotificationResponse;
import com.justiceserve.entity.Notification;
import com.justiceserve.entity.User;
import com.justiceserve.exception.ResourceNotFoundException;
import com.justiceserve.repository.NotificationRepository;
import com.justiceserve.repository.UserRepository;
import com.justiceserve.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * NotificationServiceImpl – in-app notification delivery.
 * DB table: notifications
 */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repo;
    private final UserRepository userRepo;

    /** Inserts notification row; called by other services automatically. */
    @Override
    public NotificationResponse send(NotificationRequest req) {
        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + req.getUserId()));
        Notification n = Notification.builder()
                .user(user).entityId(req.getEntityId())
                .message(req.getMessage()).category(req.getCategory()).build();
        return NotificationResponse.from(repo.save(n));
    }

    /** Returns all notifications for the authenticated user, newest first. */
    @Override
    public List<NotificationResponse> getByUser(Long userId) {
        return repo.findByUserUserIdOrderByCreatedDateDesc(userId)
                .stream().map(NotificationResponse::from).toList();
    }

    /** Updates notifications.status → READ. Angular calls this when user opens notification. */
    @Override
    public NotificationResponse markRead(Long id) {
        Notification n = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        n.setStatus(Notification.NotificationStatus.READ);
        return NotificationResponse.from(repo.save(n));
    }

    /** Returns count of UNREAD notifications – used for bell badge number in Angular navbar. */
    @Override
    public long countUnread(Long userId) {
        return repo.countByUserUserIdAndStatus(userId, Notification.NotificationStatus.UNREAD);
    }

    /** Marks all UNREAD notifications for a user as READ. */
    @Override
    public void markAllRead(Long userId) {
        List<Notification> unread = repo.findByUserUserIdAndStatus(userId, Notification.NotificationStatus.UNREAD);
        unread.forEach(n -> n.setStatus(Notification.NotificationStatus.READ));
        repo.saveAll(unread);
    }
}
