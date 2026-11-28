package com.mockmatch;

import com.mockmatch.user.AdminAccountFactory;
import com.mockmatch.user.NewAccount;
import com.mockmatch.user.StudentAccountFactory;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.util.Set;

/** Builds in-memory users (with ids) for plain unit tests. */
public final class TestUsers {
    @SuppressWarnings("deprecation")
    private static final StudentAccountFactory STUDENTS =
            new StudentAccountFactory(NoOpPasswordEncoder.getInstance(), Clock.systemUTC());
    @SuppressWarnings("deprecation")
    private static final AdminAccountFactory ADMINS =
            new AdminAccountFactory(NoOpPasswordEncoder.getInstance(), Clock.systemUTC());

    private TestUsers() {
    }

    public static User student(long id, String name, Set<Topic> wants, Set<Topic> coaches) {
        User u = STUDENTS.create(new NewAccount(name.toLowerCase() + "@test.dev", name, "password123", "UTC",
                wants, coaches));
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    public static User admin(long id) {
        User u = ADMINS.create(new NewAccount("admin@test.dev", "Admin", "password123", "UTC", Set.of(), Set.of()));
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
