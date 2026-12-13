package com.mockmatch.notification;

/** Everything that can happen to an invitation that someone may want to hear about. */
public enum InvitationEventType {
    CREATED, ACCEPTED, DECLINED, CANCELLED, EXPIRED, COMPLETED, MEETING_LINK_CHANGED, FEEDBACK_LEFT, REMINDER
}
