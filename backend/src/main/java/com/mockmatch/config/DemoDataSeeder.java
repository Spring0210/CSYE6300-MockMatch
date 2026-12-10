package com.mockmatch.config;

import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.notification.InvitationEventPublisher;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.profile.AvailabilitySlot;
import com.mockmatch.user.AdminAccountFactory;
import com.mockmatch.user.ExperienceLevel;
import com.mockmatch.user.NewAccount;
import com.mockmatch.user.StudentAccountFactory;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Seeds the acceptance-demo accounts on an empty database. Times are relative to "now" so the
 * scenario works on any demo day:
 * <ul>
 *   <li>Murphy wants OOD; free tonight (now + 2h) and tomorrow 19:00, 20:00, 21:00.</li>
 *   <li>Ben can coach OOD; free tonight only, so 1 common slot, but the earliest one.</li>
 *   <li>Kevin can coach OOD; free tomorrow 19:00, 20:00, 21:00, so 3 common slots.</li>
 * </ul>
 * "Earliest available" ranks Ben first; "Most common slots" ranks Kevin first. Ben lives in
 * America/Los_Angeles, so "Similar time zone" also ranks Kevin first (Murphy and Kevin share a zone).
 * Kevin and Murphy also had an OOD session yesterday at 19:00 (COMPLETED), so written feedback can
 * be shown straight away.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    public static final String DEMO_PASSWORD = "password123";
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final AvailabilityRepository slots;
    private final InvitationRepository invitations;
    private final InvitationEventPublisher events;
    private final StudentAccountFactory students;
    private final AdminAccountFactory admins;
    private final Clock clock;
    private final boolean enabled;
    private final ZoneId zone;

    public DemoDataSeeder(UserRepository users, AvailabilityRepository slots, InvitationRepository invitations,
                          InvitationEventPublisher events, StudentAccountFactory students,
                          AdminAccountFactory admins, Clock clock,
                          @Value("${mockmatch.seed-demo-data:true}") boolean enabled,
                          @Value("${mockmatch.demo-timezone:America/New_York}") String zone) {
        this.users = users;
        this.slots = slots;
        this.invitations = invitations;
        this.events = events;
        this.students = students;
        this.admins = admins;
        this.clock = clock;
        this.enabled = enabled;
        this.zone = ZoneId.of(zone);
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        String tz = zone.getId();
        users.save(admins.create(new NewAccount("admin@mockmatch.dev", "Admin", DEMO_PASSWORD, tz, Set.of(), Set.of())));
        User murphy = users.save(students.create(new NewAccount("murphy@mockmatch.dev", "Murphy", DEMO_PASSWORD, tz,
                Set.of(Topic.OOD), Set.of(Topic.ALGORITHM))));
        User ben = users.save(students.create(new NewAccount("ben@mockmatch.dev", "Ben", DEMO_PASSWORD,
                "America/Los_Angeles",
                Set.of(Topic.ALGORITHM), Set.of(Topic.OOD))));
        User kevin = users.save(students.create(new NewAccount("kevin@mockmatch.dev", "Kevin", DEMO_PASSWORD, tz,
                Set.of(Topic.ALGORITHM), Set.of(Topic.OOD))));

        murphy.updateAbout("Preparing for OOD rounds; happy to run LeetCode mediums with you.",
                ExperienceLevel.INTERMEDIATE, "Backend SWE, New Grad");
        ben.updateAbout("Two internships; I like drawing class diagrams.", ExperienceLevel.ADVANCED, "Full-stack SWE");
        kevin.updateAbout("Just started interview prep.", ExperienceLevel.BEGINNER, "SWE Intern");

        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(zone);
        ZonedDateTime tonight = now.truncatedTo(ChronoUnit.HOURS).plusHours(2);
        LocalDate tomorrow = now.toLocalDate().plusDays(1);
        ZonedDateTime t19 = ZonedDateTime.of(tomorrow, LocalTime.of(19, 0), zone);
        ZonedDateTime t20 = t19.plusHours(1);
        ZonedDateTime t21 = t19.plusHours(2);

        addSlots(murphy, tonight, t19, t20, t21);
        addSlots(ben, tonight, ZonedDateTime.of(tomorrow.plusDays(1), LocalTime.of(10, 0), zone));
        addSlots(kevin, t19, t20, t21);
        seedCompletedSession(kevin, murphy, ZonedDateTime.of(now.toLocalDate().minusDays(1), LocalTime.of(19, 0), zone));
        log.info("Seeded demo accounts (password '{}'): admin@, murphy@, ben@, kevin@mockmatch.dev", DEMO_PASSWORD);
    }

    /** A finished session, created and driven through the normal lifecycle so its notifications exist too. */
    private void seedCompletedSession(User sender, User receiver, ZonedDateTime start) {
        Instant invitedAt = start.toInstant().minus(Duration.ofDays(1));
        Invitation session = Invitation.builder().from(sender).to(receiver).topic(Topic.ALGORITHM)
                .startingAt(start.toInstant()).message("Mock Algorithm round: two LeetCode mediums?")
                .createdAt(invitedAt).build();
        session.accept(receiver.getId(), invitedAt.plus(Duration.ofHours(2)));
        session.advanceClock(session.getEndTime());
        events.publishAll(invitations.save(session));
    }

    private void addSlots(User user, ZonedDateTime... times) {
        for (ZonedDateTime t : times) {
            slots.save(new AvailabilitySlot(user, t.toInstant()));
        }
    }
}
