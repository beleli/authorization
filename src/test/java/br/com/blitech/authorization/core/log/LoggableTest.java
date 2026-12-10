package br.com.blitech.authorization.core.log;

import br.com.blitech.authorization.api.utlis.ObjectMapperProvider;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggableTest {

    private TestLoggable testLoggable;

    @BeforeEach
    void setUp() {
        testLoggable = new TestLoggable();
    }

    @Test
    void testToLog() {
        String log = testLoggable.toLog();
        assertNotNull(log);
        assertTrue(log.contains("TestLoggable"));
        assertTrue(log.contains("name=Ca**** Be****"));
        assertTrue(log.contains("email=b*****@g****.com"));
        assertTrue(log.contains("address=135 B*****"));
        assertTrue(log.contains("cpf=123*****01"));
        assertTrue(log.contains("token=*****"));
    }

    @Test
    void testToJsonLog() {
        String jsonLog = testLoggable.toJsonLog();
        assertNotNull(jsonLog);
        assertTrue(jsonLog.contains("\"name\":\"Ca**** Be****\""));
        assertTrue(jsonLog.contains("\"email\":\"b*****@g****.com\""));
        assertTrue(jsonLog.contains("\"address\":\"135 B*****\""));
        assertTrue(jsonLog.contains("\"token\":\"*****\""));
    }

    @Test
    void testToJsonLogWithEmptyAndShortValues() {
        TestLoggable empty = new TestLoggable();
        empty.name = "";
        empty.email = "";
        empty.address = "123";
        empty.cpf = "12";
        empty.token = "";

        String jsonLog = empty.toJsonLog();
        assertNotNull(jsonLog);
        assertTrue(jsonLog.contains("\"name\":\"\""));
        assertTrue(jsonLog.contains("\"address\":\"***\""));
        assertTrue(jsonLog.contains("\"cpf\":\"**\""));
    }

    @Test
    void testToJsonLogPreservesEscapedCharactersAndNestedLoggables() throws Exception {
        String text = "quote \" and slash \\";
        NestedLoggable nested = new NestedLoggable(text, "sensitive");
        NestedContainer container = new NestedContainer(nested, List.of(nested));

        JsonNode json = ObjectMapperProvider.INSTANCE.readTree(container.toJsonLog());

        assertEquals(text, json.get("child").get("text").asText());
        assertEquals("*****", json.get("child").get("token").asText());
        assertEquals(text, json.get("children").get(0).get("text").asText());
        assertEquals("*****", json.get("children").get(0).get("token").asText());
    }

    static class TestLoggable implements Loggable {
        @MaskProperty(format = LogMaskFormat.NAME)
        private String name = "Carlos Beleli";
        @MaskProperty(format = LogMaskFormat.EMAIL)
        private String email = "beleli@gmail.com";
        @MaskProperty(format = LogMaskFormat.ADDRESS)
        private String address = "135 Brompton Road";
        @MaskProperty(format = LogMaskFormat.CPF)
        private String cpf = "12345678901";
        @MaskProperty
        private String token = "token";
        private OffsetDateTime timestamp = OffsetDateTime.now();
    }

    static class NestedContainer implements Loggable {
        private final NestedLoggable child;
        private final List<NestedLoggable> children;

        NestedContainer(NestedLoggable child, List<NestedLoggable> children) {
            this.child = child;
            this.children = children;
        }
    }

    static class NestedLoggable implements Loggable {
        private final String text;
        @MaskProperty
        private final String token;

        NestedLoggable(String text, String token) {
            this.text = text;
            this.token = token;
        }
    }
}