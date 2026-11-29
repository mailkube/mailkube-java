package com.mailkube.model;

/**
 * A spam complaint, as the recipient's mailbox provider reported it through a feedback loop.
 *
 * @param recipient the lowercased address that complained, now suppressed
 * @param timestamp when the provider's report arrived
 * @param feedbackType the kind of complaint; {@code "abuse"} today, kept a string so a new kind never breaks parsing
 * @param provider the domain of the feedback loop that sent the report, e.g. {@code "yahoo.com"}
 */
public record ComplaintContext(String recipient, String timestamp, String feedbackType, String provider) {}
