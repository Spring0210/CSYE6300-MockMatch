package com.mockmatch.notification;

import com.mockmatch.invitation.Invitation;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * <b>Observer pattern (subject).</b> Keeps the list of registered observers and notifies each of
 * them, in registration order, about every invitation change. The invitation code knows only this
 * class, so new channels (e-mail, push) are added as new observers without touching it.
 */
@Component
public class InvitationEventPublisher {
    private final List<InvitationObserver> observers = new CopyOnWriteArrayList<>();

    /** Spring passes every {@link InvitationObserver} bean; each one is attached at start-up. */
    public InvitationEventPublisher(List<InvitationObserver> initialObservers) {
        initialObservers.forEach(this::attach);
    }

    public void attach(InvitationObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(InvitationObserver observer) {
        observers.remove(observer);
    }

    public void publish(InvitationEvent event) {
        for (InvitationObserver observer : observers) {
            observer.onInvitationEvent(event);
        }
    }

    /** Publishes, in order, every event the invitation recorded since the last call. */
    public void publishAll(Invitation invitation) {
        invitation.drainEvents().forEach(this::publish);
    }
}
