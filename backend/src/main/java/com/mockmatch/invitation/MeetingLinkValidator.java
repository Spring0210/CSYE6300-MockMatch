package com.mockmatch.invitation;

import com.mockmatch.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Accepts only https links to Zoom, Google Meet or Microsoft Teams. */
@Component
public class MeetingLinkValidator {
    private final List<String> allowedHosts;

    public MeetingLinkValidator(@Value("${mockmatch.meeting-link-hosts}") String hosts) {
        this.allowedHosts = Arrays.stream(hosts.split(",")).map(String::trim).filter(h -> !h.isEmpty()).toList();
    }

    public String validate(String link) {
        if (link == null || link.isBlank()) {
            throw ApiException.badRequest("Meeting link is required");
        }
        String trimmed = link.trim();
        if (trimmed.length() > 500) {
            throw ApiException.badRequest("Meeting link is too long");
        }
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("That is not a valid link");
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        boolean allowed = allowedHosts.stream().anyMatch(h -> host.equals(h) || host.endsWith("." + h));
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !allowed) {
            throw ApiException.badRequest("Use an https link from Zoom, Google Meet or Microsoft Teams");
        }
        return trimmed;
    }
}
