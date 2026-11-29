package com.mailkube.model;

import java.util.Map;

/**
 * A recipient reported a message as spam.
 *
 * @param createdAt when the event was raised
 * @param message the message the event is about
 * @param complaint what the recipient's provider reported
 * @param raw the whole decoded payload, so a field this release predates is never lost
 */
public record EmailComplainedEvent(
        String createdAt, MessageContext message, ComplaintContext complaint, Map<String, Object> raw)
        implements WebhookEvent {

    /** The {@code type} this event arrives as. */
    public static final String TYPE = "email.complained";

    @Override
    public String type() {
        return TYPE;
    }
}
