package com.mockmatch.config;

import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.profile.AvailabilitySlot;
import com.mockmatch.user.AdminAccountFactory;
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
 * "Earliest available" ranks Ben first; "Most common slots" ranks Kevin first.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    public static final String DEMO_PASSWORD = "password123";
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final AvailabilityRepository slots;
    private final StudentAccountFactory students;
    private final AdminAccountFactory admins;
    private final Clock clock;
    private final boolean enabled;
    private final ZoneId zone;

    public DemoDataSeeder(UserRepository users, AvailabilityRepository slots, StudentAccountFactory students,
                          AdminAccountFactory admins, Clock clock,
                          @Value("${mockmatch.seed-demo-data:true}") boolean enabled,
                          @Value("${mockmatch.demo-timezone:America/New_York}") String zone) {
        this.users = users;
        this.slots = slots;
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
        User ben = users.save(students.create(new NewAccount("ben@mockmatch.dev", "Ben", DEMO_PASSWORD, tz,
                Set.of(Topic.ALGORITHM), Set.of(Topic.OOD))));
        User kevin = users.save(students.create(new NewAccount("kevin@mockmatch.dev", "Kevin", DEMO_PASSWORD, tz,
                Set.of(Topic.ALGORITHM), Set.of(Topic.OOD))));

        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(zone);
        ZonedDateTime tonight = now.truncatedTo(ChronoUnit.HOURS).plusHours(2);
        LocalDate tomorrow = now.toLocalDate().plusDays(1);
        ZonedDateTime t19 = ZonedDateTime.of(tomorrow, LocalTime.of(19, 0), zone);
        ZonedDateTime t20 = t19.plusHours(1);
        ZonedDateTime t21 = t19.plusHours(2);

        addSlots(murphy, tonight, t19, t20, t21);
        addSlots(ben, tonight, ZonedDateTime.of(tomorrow.plusDays(1), LocalTime.of(10, 0), zone));
        addSlots(kevin, t19, t20, t21);
        log.info("Seeded demo accounts (password '{}'): admin@, murphy@, ben@, kevin@mockmatch.dev", DEMO_PASSWORD);
    }

    private void addSlots(User user, ZonedDateTime... times) {
        for (ZonedDateTime t : times) {
            slots.save(new AvailabilitySlot(user, t.toInstant()));
        }
    }
}
