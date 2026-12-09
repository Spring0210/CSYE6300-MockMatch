package com.mockmatch.matching;

import com.mockmatch.auth.CurrentUser;
import com.mockmatch.matching.MatchingService.RecommendationResult;
import com.mockmatch.matching.MatchingService.StrategyInfo;
import com.mockmatch.user.Topic;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Exposes partner recommendations and the list of available ranking strategies. */
@RestController
@RequestMapping("/api/recommendations")
public class MatchingController {
    private final MatchingService matching;

    public MatchingController(MatchingService matching) {
        this.matching = matching;
    }

    @GetMapping
    public RecommendationResult recommend(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me,
                                          @RequestParam(required = false) Topic topic,
                                          @RequestParam(required = false) String strategy) {
        // topic/strategy are optional filters; service falls back to defaults when omitted.
        return matching.recommend(me.id(), topic, strategy);
    }

    /** Lists the selectable ranking strategies (id + label) for the recommendations UI. */
    @GetMapping("/strategies")
    public List<StrategyInfo> strategies() {
        return matching.strategies();
    }
}
