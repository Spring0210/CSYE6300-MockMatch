package com.mockmatch.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 60)
    private String displayName;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    /** IANA zone such as America/New_York; informational, times are stored in UTC. */
    @Column(length = 50)
    private String timezone;

    /** Question types this user wants to be interviewed on. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_practice_topics", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "topic", length = 20)
    private Set<Topic> wantsToPractice = new HashSet<>();

    /** Question types this user can act as interviewer for. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_coach_topics", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "topic", length = 20)
    private Set<Topic> canCoach = new HashSet<>();

    @Column(nullable = false)
    private Instant createdAt;

    public static final int MAX_BIO = 500;
    public static final int MAX_TARGET_ROLES = 120;

    /** Optional "about me" shown to potential partners. Nullable so Milestone 1 databases upgrade in place. */
    @Column(length = MAX_BIO)
    private String bio;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ExperienceLevel experienceLevel;

    /** Free text such as "Backend SWE, New Grad". */
    @Column(length = MAX_TARGET_ROLES)
    private String targetRoles;

    protected User() {
        // JPA
    }

    /** Package-private: accounts are created only through an {@link AccountFactory}. */
    User(String email, String displayName, String passwordHash, Role role, String timezone, Instant createdAt) {
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.timezone = timezone;
        this.createdAt = createdAt;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean canCoach(Topic topic) {
        return canCoach.contains(topic);
    }

    public void updateProfile(String displayName, String timezone,
                              Collection<Topic> wantsToPractice, Collection<Topic> canCoach) {
        if (displayName != null && !displayName.isBlank()) {
            this.displayName = displayName.trim();
        }
        if (timezone != null && !timezone.isBlank()) {
            this.timezone = timezone.trim();
        }
        if (wantsToPractice != null) {
            this.wantsToPractice.clear();
            this.wantsToPractice.addAll(wantsToPractice);
        }
        if (canCoach != null) {
            this.canCoach.clear();
            this.canCoach.addAll(canCoach);
        }
    }

    /** Null leaves a field unchanged; a blank string clears it. */
    public void updateAbout(String bio, ExperienceLevel experienceLevel, String targetRoles) {
        if (bio != null) {
            this.bio = bio.isBlank() ? null : bio.trim();
        }
        if (experienceLevel != null) {
            this.experienceLevel = experienceLevel;
        }
        if (targetRoles != null) {
            this.targetRoles = targetRoles.isBlank() ? null : targetRoles.trim();
        }
    }

    public String getBio() {
        return bio;
    }

    public ExperienceLevel getExperienceLevel() {
        return experienceLevel;
    }

    public String getTargetRoles() {
        return targetRoles;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getTimezone() {
        return timezone;
    }

    public Set<Topic> getWantsToPractice() {
        return wantsToPractice.isEmpty() ? EnumSet.noneOf(Topic.class) : EnumSet.copyOf(wantsToPractice);
    }

    public Set<Topic> getCanCoach() {
        return canCoach.isEmpty() ? EnumSet.noneOf(Topic.class) : EnumSet.copyOf(canCoach);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
