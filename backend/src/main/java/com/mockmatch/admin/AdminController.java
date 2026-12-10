package com.mockmatch.admin;

import com.mockmatch.invitation.InvitationDtos.InvitationView;
import com.mockmatch.invitation.InvitationService;
import com.mockmatch.notification.NotificationDtos.AuditLogView;
import com.mockmatch.notification.NotificationService;
import com.mockmatch.user.UserRepository;
import com.mockmatch.user.UserView;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only oversight for administrators (role checked by AuthInterceptor for /api/admin/**). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserRepository users;
    private final InvitationService invitations;
    private final NotificationService notifications;

    public AdminController(UserRepository users, InvitationService invitations, NotificationService notifications) {
        this.users = users;
        this.invitations = invitations;
        this.notifications = notifications;
    }

    @GetMapping("/users")
    @Transactional(readOnly = true)
    public List<UserView> users() {
        return users.findAll().stream().map(UserView::of).toList();
    }

    @GetMapping("/invitations")
    public List<InvitationView> invitations() {
        return invitations.listAll();
    }

    /** Every invitation event, newest first (written by the AuditLogObserver). */
    @GetMapping("/audit-log")
    public List<AuditLogView> auditLog() {
        return notifications.auditLog();
    }
}
