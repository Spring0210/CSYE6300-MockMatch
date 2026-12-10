package com.mockmatch.notification;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** <b>Concrete observer.</b> Writes one audit-log row for every invitation event. */
@Component
@Order(2)
public class AuditLogObserver implements InvitationObserver {
    private final AuditLogRepository log;

    public AuditLogObserver(AuditLogRepository log) {
        this.log = log;
    }

    @Override
    public void onInvitationEvent(InvitationEvent event) {
        String actor = event.bySystem() ? "system" : event.actorName();
        String summary = event.type() + " invitation #" + event.invitationId() + " by " + actor
                + (event.note() == null ? "" : " (" + event.note() + ")");
        log.save(new AuditLogEntry(event, summary));
    }
}
