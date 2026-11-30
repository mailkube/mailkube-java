package com.mailkube;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mailkube.exception.MailkubeException;
import com.mailkube.internal.Config;
import com.mailkube.internal.SendTransport;
import com.mailkube.model.Email;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A caller value that travels as an HTTP header, and the one rule about which values may.
 *
 * <p>The JDK's {@code HttpRequest.Builder.header} refuses a value above U+00FF or carrying CR or
 * LF with an {@code IllegalArgumentException}, and lets a Latin-1 character through as a raw byte.
 * Neither is acceptable from an SDK: the first escapes its exception hierarchy, the second is a
 * byte the server never issued. These tests pin the contract's answer instead.
 */
class HeaderValueTest {

    private static final String UNSENDABLE = "é,ÿ,😀,\r,\n,é\r\n";

    /** One value per kind of refusal: Latin-1, the byte just inside the JDK limit, an emoji, CR, LF. */
    private static final String[] BAD_VALUES = {"café", "yÿ", "smile😀", "a\rb", "a\nb"};

    @ParameterizedTest
    @ValueSource(strings = {"café/1.0", "cliÿ/1.0", "cli/1.0 😀", "cli/1.0\rx", "cli/1.0\nx"})
    void aUserAgentSuffixThatCannotBeSentIsDroppedWhole(String suffix) throws IOException {
        try (StubServer server = new StubServer(request -> StubServer.Reply.ok("{\"id\":\"abc\"}"))) {
            try (MailkubeClient client = ClientTest.clientWithSuffix(server, suffix)) {
                client.emails().send(ClientTest.minimal().build());
            }

            assertEquals(
                    "mailkube-java/" + Version.current(),
                    server.received().getFirst().header("User-Agent"));
        }
    }

    @Test
    void anAsciiSuffixIsStillSent() throws IOException {
        try (StubServer server = new StubServer(request -> StubServer.Reply.ok("{\"id\":\"abc\"}"))) {
            try (MailkubeClient client = ClientTest.clientWithSuffix(server, " my-cli/1.0.0 ")) {
                client.emails().send(ClientTest.minimal().build());
            }

            assertEquals(
                    "mailkube-java/" + Version.current() + " my-cli/1.0.0",
                    server.received().getFirst().header("User-Agent"));
        }
    }

    @Test
    void anApiKeyFromTheBuilderThatCannotBeSentRaisesTheBaseErrorWhenTheClientIsBuilt() {
        for (String key : BAD_VALUES) {
            MailkubeException error = assertThrows(
                    MailkubeException.class,
                    () -> MailkubeClient.builder()
                            .apiKey(key)
                            .environment(Map.of())
                            .build());

            assertEquals(MailkubeException.class, error.getClass(), "the base error, not a subtype");
            assertTrue(error.getMessage().contains("apiKey"), error.getMessage());
            assertFalse(error.getMessage().contains(key), "the message must not carry the value");
        }
    }

    @Test
    void anApiKeyFromTheEnvironmentThatCannotBeSentNamesTheVariable() {
        for (String key : BAD_VALUES) {
            MailkubeException error = assertThrows(
                    MailkubeException.class,
                    () -> MailkubeClient.builder()
                            .environment(Map.of(Config.ENV_API_KEY, key))
                            .build());

            assertEquals(MailkubeException.class, error.getClass());
            assertTrue(error.getMessage().contains(Config.ENV_API_KEY), error.getMessage());
            assertFalse(error.getMessage().contains(key), "the message must not carry the value");
        }
    }

    @Test
    void anIdempotencyKeyThatCannotBeSentRaisesBeforeAnyRequestOnTheRealTransport() throws IOException {
        try (StubServer server = new StubServer(request -> StubServer.Reply.ok("{\"id\":\"abc\"}"))) {
            try (MailkubeClient client = ClientTest.client(server)) {
                for (String key : BAD_VALUES) {
                    MailkubeException error = assertThrows(
                            MailkubeException.class,
                            () -> client.emails()
                                    .send(ClientTest.minimal()
                                            .idempotencyKey(key)
                                            .build()));

                    assertEquals(MailkubeException.class, error.getClass());
                    assertTrue(error.getMessage().contains("idempotencyKey"), error.getMessage());
                    assertFalse(error.getMessage().contains(key), "the message must not carry the value");
                }
            }
            assertTrue(server.received().isEmpty(), "nothing may reach the wire");
        }
    }

    @Test
    void anIdempotencyKeyThatCannotBeSentNeverReachesTheTransport() {
        AtomicInteger calls = new AtomicInteger();
        SendTransport transport = spec -> {
            calls.incrementAndGet();
            return new Email("abc", null, false, null, null, null);
        };
        MailkubeClient client = MailkubeClient.builder()
                .apiKey("mk_test")
                .environment(Map.of())
                .transport(transport)
                .build();

        for (String key : BAD_VALUES) {
            assertThrows(
                    MailkubeException.class,
                    () -> client.emails()
                            .send(ClientTest.minimal().idempotencyKey(key).build()));
        }

        assertEquals(0, calls.get());
    }

    @Test
    void anAsciiIdempotencyKeyIsSentAsItIs() throws IOException {
        try (StubServer server = new StubServer(request -> StubServer.Reply.ok("{\"id\":\"abc\"}"))) {
            try (MailkubeClient client = ClientTest.client(server)) {
                client.emails()
                        .send(ClientTest.minimal().idempotencyKey("order-42 v1").build());
            }

            assertEquals("order-42 v1", server.received().getFirst().header("Idempotency-Key"));
        }
    }
}
