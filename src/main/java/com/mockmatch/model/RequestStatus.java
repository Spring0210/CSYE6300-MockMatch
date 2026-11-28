package com.mockmatch.model;

public enum RequestStatus {
    /** Waiting for a match. */
    OPEN,
    /** A session has been proposed or scheduled for this request. */
    MATCHED,
    /** The resulting session finished; the request is done. */
    FULFILLED
}
