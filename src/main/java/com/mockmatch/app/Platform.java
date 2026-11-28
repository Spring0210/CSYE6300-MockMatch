package com.mockmatch.app;

import com.mockmatch.mediator.InterviewMatchmaker;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.repository.PlatformRepository;
import com.mockmatch.util.IdGenerator;

/** Wires the components together. One instance = one independent platform. */
public final class Platform {
    private final PlatformRepository repository = new PlatformRepository();
    private final MatchmakingMediator mediator = new InterviewMatchmaker(repository, new IdGenerator());

    public PlatformRepository repository() {
        return repository;
    }

    public MatchmakingMediator mediator() {
        return mediator;
    }
}
