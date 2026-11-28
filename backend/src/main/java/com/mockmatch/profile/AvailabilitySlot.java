package com.mockmatch.profile;

import com.mockmatch.invitation.Invitation;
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

/** One 60-minute block in which a user is free to practise (stored in UTC). */
@Entity
@Table(name = "availability_slots",
        uniqueConstraints = @UniqueConstraint(name = "uk_slot_user_start", columnNames = {"user_id", "startTime"}))
public class AvailabilitySlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private Instant startTime;

    protected AvailabilitySlot() {
    }

    public AvailabilitySlot(User user, Instant startTime) {
        this.user = user;
        this.startTime = startTime;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return startTime.plus(Invitation.SESSION_LENGTH);
    }
}
