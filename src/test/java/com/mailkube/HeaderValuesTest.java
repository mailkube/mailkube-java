package com.mailkube;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mailkube.exception.MailkubeException;
import com.mailkube.internal.HeaderValues;
import org.junit.jupiter.api.Test;

/** The single predicate and the single error factory every header-bound caller value goes through. */
class HeaderValuesTest {

    @Test
    void thePredicateAcceptsAsciiWithoutLineBreaksOnly() {
        assertTrue(HeaderValues.isSendable("mk_abc-123 /._"));
        assertTrue(HeaderValues.isSendable(""));
        assertTrue(HeaderValues.isSendable("\u007f"));
        assertFalse(HeaderValues.isSendable("\u0080"));
        assertFalse(HeaderValues.isSendable("é"));
        assertFalse(HeaderValues.isSendable("ÿ"));
        assertFalse(HeaderValues.isSendable("😀"));
        assertFalse(HeaderValues.isSendable("a\rb"));
        assertFalse(HeaderValues.isSendable("a\nb"));
    }

    @Test
    void theRequirementReturnsTheValueOrNamesTheParameter() {
        assertEquals("ok", HeaderValues.require("idempotencyKey", "ok"));
        assertNull(HeaderValues.require("idempotencyKey", null));

        MailkubeException error = assertThrows(MailkubeException.class, () -> HeaderValues.require("p", "é"));

        assertEquals(MailkubeException.class, error.getClass());
        assertEquals(
                "p contains a non-ASCII character or a line break, so it cannot be sent as a header.",
                error.getMessage());
    }
}
