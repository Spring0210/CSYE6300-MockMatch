package com.mockmatch.block;

import com.mockmatch.block.BlockDtos.BlockView;
import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.notification.InvitationEventPublisher;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Block and unblock other students. Matching reads blocks through BlockedPartnerEligibilityDecorator. */
@Service
public class BlockService {
    static final String CANCEL_NOTE = "One of you is no longer available to practise together";

    private final UserBlockRepository blocks;
    private final UserRepository users;
    private final InvitationRepository invitations;
    private final InvitationEventPublisher events;
    private final Clock clock;

    public BlockService(UserBlockRepository blocks, UserRepository users, InvitationRepository invitations,
                        InvitationEventPublisher events, Clock clock) {
        this.blocks = blocks;
        this.users = users;
        this.invitations = invitations;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<BlockView> list(Long me) {
        return blocks.findByBlockerIdOrderByCreatedAtDesc(me).stream().map(BlockView::of).toList();
    }

    /** Idempotent. Pending invitations between the two are cancelled; confirmed sessions are left alone. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BlockView block(Long me, Long userId) {
        if (me.equals(userId)) {
            throw ApiException.badRequest("You cannot block yourself");
        }
        User target = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (target.isAdmin()) {
            throw ApiException.badRequest("Administrator accounts cannot be blocked");
        }
        var existing = blocks.findByBlockerIdAndBlockedId(me, userId);
        if (existing.isPresent()) {
            return BlockView.of(existing.get());
        }
        users.lockSchedules(me, userId);
        Instant now = Instant.now(clock);
        UserBlock block = blocks.save(new UserBlock(users.getReferenceById(me), target, now));
        for (Invitation pending : invitations.findPendingBetween(me, userId)) {
            pending.cancel(null, CANCEL_NOTE, now);
            events.publishAll(pending);
        }
        return BlockView.of(block);
    }

    @Transactional
    public void unblock(Long me, Long userId) {
        blocks.findByBlockerIdAndBlockedId(me, userId).ifPresent(blocks::delete);
    }
}
