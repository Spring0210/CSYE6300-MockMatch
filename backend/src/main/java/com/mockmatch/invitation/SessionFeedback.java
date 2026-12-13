package com.mockmatch.invitation;

import com.mockmatch.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/** Written feedback one participant leaves for the other after a completed session. */
@Entity
@Table(name = "session_feedback",
        uniqueConstraints = @UniqueConstraint(name = "uk_feedback_author", columnNames = {"invitation_id", "author_id"}))
public class SessionFeedback {
    public static final int MAX_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invitation_id")
    private Invitation invitation;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @Column(nullable = false, length = MAX_LENGTH)
    private String text;

    /** Optional, so existing feedback remains valid and does not affect the average. */
    private Integer rating;

    @Column(nullable = false)
    private Instant createdAt;

    protected SessionFeedback() {
    }

    SessionFeedback(Invitation invitation, User author, User recipient, String text, Integer rating, Instant createdAt) {
        this.invitation = invitation;
        this.author = author;
        this.recipient = recipient;
        this.text = text;
        this.rating = rating;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public User getAuthor() {
        return author;
    }

    public User getRecipient() {
        return recipient;
    }

    public String getText() {
        return text;
    }

    public Integer getRating() {
        return rating;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
