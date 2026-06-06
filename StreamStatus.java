package com.liveshop.entity;

/** Lifecycle of a stream. The user site separates streams by this status. */
public enum StreamStatus {
    SCHEDULED,  // upcoming, not yet started
    LIVE,       // currently broadcasting
    ENDED       // finished; still viewable as a "past stream", products still buyable
}
