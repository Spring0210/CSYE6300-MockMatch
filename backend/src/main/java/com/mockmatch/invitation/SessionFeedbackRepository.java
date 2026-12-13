package com.mockmatch.invitation;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

/** Matching only needs aggregate scores. Private comments stay with the session. */
public interface SessionFeedbackRepository extends Repository<SessionFeedback, Long> {
    interface RatingSummary {
        Long getRecipientId();
        Double getAverageRating();
        long getRatingCount();
    }

    @Query("""
            select f.recipient.id as recipientId, avg(f.rating) as averageRating, count(f.rating) as ratingCount
            from SessionFeedback f
            where f.rating is not null
            group by f.recipient.id
            """)
    List<RatingSummary> ratingsByRecipient();
}
