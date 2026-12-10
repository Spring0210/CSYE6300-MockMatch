package com.mockmatch.matching.eligibility;

import com.mockmatch.user.Topic;

import java.util.stream.Collectors;

/** Adds a shared-topic or reciprocal-coaching explanation to an eligible pair. */
public final class TopicEligibilityDecorator implements PartnerEligibility {
    private final PartnerEligibility wrapped;

    public TopicEligibilityDecorator(PartnerEligibility wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public boolean evaluate(MatchContext ctx) {
        if (!wrapped.evaluate(ctx)) {
            return false;
        }
        var partner = ctx.candidate();
        if (partner.getWantsToPractice().contains(ctx.topic())) {
            ctx.setTopicMatchReason("Both want to practise " + ctx.topic().label());
            return true;
        }
        if (partner.canCoach(ctx.topic())) {
            String returnTopics = partner.getWantsToPractice().stream()
                    .filter(ctx.requester()::canCoach).map(Topic::label).collect(Collectors.joining(" or "));
            if (!returnTopics.isEmpty()) {
                ctx.setTopicMatchReason("Can coach you on " + ctx.topic().label() + " · You can coach them on " + returnTopics);
                return true;
            }
        }
        ctx.reject("No shared practice topic or two-way coaching match with " + partner.getDisplayName());
        return false;
    }
}
