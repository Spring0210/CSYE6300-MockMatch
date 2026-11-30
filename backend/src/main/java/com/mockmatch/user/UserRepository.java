package com.mockmatch.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRole(Role role);

    /** Serializes schedule changes even when the relevant invitation or time slot does not exist yet. */
    @Query(value = "select id from users where id = :id for update", nativeQuery = true)
    Optional<Long> lockSchedule(@Param("id") Long id);

    default void lockSchedules(Long first, Long second) {
        lockSchedule(Math.min(first, second));
        if (!first.equals(second)) {
            lockSchedule(Math.max(first, second));
        }
    }
}
