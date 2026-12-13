package com.mockmatch.invitation;

import com.mockmatch.user.Topic;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

public final class InvitationDtos {
    private InvitationDtos() {
    }

    /** message is an optional note to the receiver, shown alongside the invitation. */
    public record CreateInvitationRequest(@NotNull Long receiverId, @NotNull Topic topic, @NotNull Instant start,
                                          @Size(max = 500) String message) {
    }

    /** Optional free-text reason attached to a decline/cancel action. */
    public record ReasonRequest(@Size(max = 200) String reason) {
    }

    /** Null/blank clears the meeting link. */
    public record MeetingLinkRequest(String meetingLink) {
    }

    public record PersonView(Long id, String displayName) {
    }

    public record FeedbackRequest(@NotBlank(message = "Write some feedback first")
                                  @Size(max = SessionFeedback.MAX_LENGTH,
                                          message = "Feedback must be at most 1000 characters") String text,
                                  @Digits(integer = 1, fraction = 0, message = "must be a whole number from 1 to 5")
                                  BigDecimal rating) {
        // Binding directly to Integer would let Jackson silently truncate fractional scores.
        public Integer score() {
            return rating == null ? null : rating.intValueExact();
        }
    }

    public record FeedbackView(String text, Integer rating, Instant createdAt) {
        static FeedbackView of(SessionFeedback f) {
            return new FeedbackView(f.getText(), f.getRating(), f.getCreatedAt());
        }
    }

    /**
     * direction is SENT or RECEIVED from the viewer's point of view (null for the admin view).
     * meetingLink and feedback are only included for participants.
     */
    public record InvitationView(Long id, PersonView sender, PersonView receiver, Topic topic,
                                 Instant start, Instant end, String message, InvitationStatus status,
                                 String statusNote, String meetingLink, String direction,
                                 Set<InvitationAction> allowedActions, Instant createdAt, Instant updatedAt,
                                 FeedbackView myFeedback, FeedbackView partnerFeedback) {

        public static InvitationView forViewer(Invitation i, Long viewerId) {
            boolean participant = i.isParticipant(viewerId);
            return new InvitationView(i.getId(), person(i.getSender().getId(), i.getSender().getDisplayName()),
                    person(i.getReceiver().getId(), i.getReceiver().getDisplayName()), i.getTopic(),
                    i.getStartTime(), i.getEndTime(), i.getMessage(), i.getStatus(), i.getStatusNote(),
                    participant ? i.getMeetingLink() : null,
                    !participant ? null : i.isSender(viewerId) ? "SENT" : "RECEIVED",
                    i.allowedActions(viewerId), i.getCreatedAt(), i.getUpdatedAt(),
                    participant ? i.feedbackFrom(viewerId).map(FeedbackView::of).orElse(null) : null,
                    participant ? i.feedbackFrom(i.counterpartOf(viewerId).getId()).map(FeedbackView::of).orElse(null)
                            : null);
        }

        private static PersonView person(Long id, String name) {
            return new PersonView(id, name);
        }
    }
}
