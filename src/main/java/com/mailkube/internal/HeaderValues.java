package com.mailkube.internal;

import com.mailkube.exception.MailkubeException;

/**
 * The one rule about which caller values may travel as an HTTP header, and the one error raised
 * when a value breaks it.
 *
 * <p>Every value a caller hands this SDK that ends up in a header (the API key, the User-Agent
 * suffix, the idempotency key) goes through here. The JDK's own check is not a substitute: it
 * throws {@link IllegalArgumentException}, which escapes the SDK's exception hierarchy, repeats
 * the offending value (an API key) in its message, and accepts a character between U+0080 and
 * U+00FF as a raw byte the server never issued. Owning the rule means the answer is the same for
 * every such value, and a new header parameter takes one call rather than a copy of the rule.
 */
public final class HeaderValues {

    /** The highest code point a header value may carry: the end of ASCII. */
    private static final int MAX_ASCII = 0x7F;

    private HeaderValues() {}

    /**
     * Whether a value can be sent as a header exactly as given.
     *
     * <p>That is the case when every character is ASCII and none is CR or LF. A character outside
     * ASCII has no single encoding in a header, and a line break could end the header early and
     * start another one.
     *
     * @param value the candidate header value
     * @return true when the value is ASCII only and holds no CR or LF
     */
    public static boolean isSendable(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c > MAX_ASCII || c == '\r' || c == '\n') {
                return false;
            }
        }
        return true;
    }

    /**
     * Return a header-bound caller value, or raise the base error when it cannot be sent.
     *
     * <p>The message names the parameter and never the value: the value may be a secret, and the
     * caller who passed it already has it.
     *
     * @param name the caller's name for the parameter, such as {@code apiKey}, or the environment
     *     variable the value came from
     * @param value the value, or null when the caller set none
     * @return the same value, unchanged; null stays null
     * @throws MailkubeException when the value holds a non-ASCII character, CR or LF
     */
    public static String require(String name, String value) {
        if (value != null && !isSendable(value)) {
            throw new MailkubeException(
                    name + " contains a non-ASCII character or a line break, so it cannot be sent as a header.");
        }
        return value;
    }
}
