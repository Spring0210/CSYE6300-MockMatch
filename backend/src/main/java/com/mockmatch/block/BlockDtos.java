package com.mockmatch.block;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class BlockDtos {
    private BlockDtos() {
    }

    public record BlockRequest(@NotNull Long userId) {
    }

    public record BlockView(Long userId, String displayName, Instant blockedAt) {
        static BlockView of(UserBlock b) {
            return new BlockView(b.getBlocked().getId(), b.getBlocked().getDisplayName(), b.getCreatedAt());
        }
    }
}
