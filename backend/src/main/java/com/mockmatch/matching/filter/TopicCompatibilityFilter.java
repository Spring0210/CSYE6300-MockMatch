package com.mockmatch.matching.filter;

import com.mockmatch.user.Topic;

import java.util.stream.Collectors;

/** Students can practise the same topic together or coach each other on different topics. */
public class TopicCompatibilityFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        var partner = ctx.candidate();
        if (partner.getWantsToPractice().contains(ctx.topic())) {
            ctx.setTopicMatchReason("Both want to practise " + ctx.topic());
            return true;
        }
        if (!partner.canCoach(ctx.topic())) {
            return false;
        }
        String returnTopics = partner.getWantsToPractice().stream()
                .filter(ctx.requester()::canCoach).map(Topic::name).collect(Collectors.joining(" or "));
        if (returnTopics.isEmpty()) {
            return false;
        }
        ctx.setTopicMatchReason("Can coach you on " + ctx.topic() + " · You can coach them on " + returnTopics);
        return true;
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return "No shared practice topic or two-way coaching match with " + ctx.candidate().getDisplayName();
    }
}
