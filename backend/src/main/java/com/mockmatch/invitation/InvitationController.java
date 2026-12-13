package com.mockmatch.invitation;

import com.mockmatch.auth.CurrentUser;
import com.mockmatch.invitation.InvitationDtos.CreateInvitationRequest;
import com.mockmatch.invitation.InvitationDtos.FeedbackRequest;
import com.mockmatch.invitation.InvitationDtos.InvitationView;
import com.mockmatch.invitation.InvitationDtos.MeetingLinkRequest;
import com.mockmatch.invitation.InvitationDtos.ReasonRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Create and manage mock-interview invitations between students/partners (accept/decline/cancel). */
@RestController
@RequestMapping("/api/invitations")
public class InvitationController {
    private final InvitationService service;

    public InvitationController(InvitationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationView create(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me,
                                 @Valid @RequestBody CreateInvitationRequest req) {
        return service.create(me.id(), req);
    }

    /** box = all | sent | received */
    @GetMapping
    public List<InvitationView> mine(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me,
                                     @RequestParam(defaultValue = "all") String box) {
        return service.listMine(me.id(), box);
    }

    @PostMapping("/{id}/accept")
    public InvitationView accept(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id) {
        return service.accept(me.id(), id);
    }

    @PostMapping("/{id}/decline")
    public InvitationView decline(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id,
                                  @Valid @RequestBody(required = false) ReasonRequest req) {
        return service.decline(me.id(), id, req == null ? null : req.reason());
    }

    @PostMapping("/{id}/cancel")
    public InvitationView cancel(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id,
                                 @Valid @RequestBody(required = false) ReasonRequest req) {
        return service.cancel(me.id(), id, req == null ? null : req.reason());
    }

    /** Written feedback for the other participant; only allowed once the session is COMPLETED. */
    @PostMapping("/{id}/feedback")
    public InvitationView feedback(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id,
                                   @Valid @RequestBody FeedbackRequest req) {
        return service.leaveFeedback(me.id(), id, req.text(), req.score());
    }

    @PutMapping("/{id}/meeting-link")
    public InvitationView meetingLink(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id,
                                      @RequestBody MeetingLinkRequest req) {
        return service.updateMeetingLink(me.id(), id, req.meetingLink());
    }
}
