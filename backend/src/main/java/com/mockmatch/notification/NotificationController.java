package com.mockmatch.notification;

import com.mockmatch.auth.CurrentUser;
import com.mockmatch.notification.NotificationDtos.NotificationView;
import com.mockmatch.notification.NotificationDtos.UnreadCount;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in user's notification inbox. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<NotificationView> list(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        return service.latest(me.id());
    }

    @GetMapping("/unread-count")
    public UnreadCount unread(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        return new UnreadCount(service.unreadCount(me.id()));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id) {
        service.markRead(me.id(), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        service.markAllRead(me.id());
    }
}
