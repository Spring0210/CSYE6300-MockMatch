package com.mockmatch.invitation.state;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.InvitationStatus;
import org.springframework.http.HttpStatus;

public class IllegalTransitionException extends ApiException {
    public IllegalTransitionException(InvitationStatus status, String action) {
        super(HttpStatus.CONFLICT, "Cannot " + action + " an invitation that is " + status.name().toLowerCase());
    }
}
