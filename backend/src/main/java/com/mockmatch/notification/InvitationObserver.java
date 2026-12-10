package com.mockmatch.notification;

/** <b>Observer pattern (observer).</b> Reacts to invitation changes published by {@link InvitationEventPublisher}. */
public interface InvitationObserver {
    void onInvitationEvent(InvitationEvent event);
}
