package com.mockmatch.model;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Common profile data for every platform user. Concrete users are created by a UserFactory. */
public abstract class User {
    private final String id;
    private final String name;
    private final String email;
    private final Level level;
    private final Set<String> skills;

    protected User(String id, String name, String email, Level level, Set<String> skills) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.level = level;
        this.skills = normalize(skills);
    }

    /** Skills are compared case-insensitively ("Java" == "java") and kept sorted for stable output. */
    public static Set<String> normalize(Set<String> raw) {
        Set<String> out = new TreeSet<>();
        for (String s : raw) {
            if (s != null && !s.isBlank()) {
                out.add(s.trim().toLowerCase(Locale.ROOT));
            }
        }
        return out;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Level getLevel() {
        return level;
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public abstract UserType getType();

    @Override
    public String toString() {
        return String.format("%s %-14s %-7s level=%-6s skills=%s", id, name, getType(), level, skills);
    }
}
