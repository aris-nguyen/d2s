package io.github.arisnguyen.d2s.pattern.creational.prototype;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Prototype pattern: document templates")
class DocumentTemplateTest {

    private DocumentTemplate master;

    @BeforeEach
    void setUp() {
        master = new DocumentTemplate("Hello {{name}}", "Body for {{name}}")
                .header("X-Campaign", "welcome")
                .attach(new Attachment("a.txt", new byte[] {1, 2, 3}));
    }

    @Nested
    @DisplayName("deep copy and mutation isolation")
    class Isolation {

        @Test
        @DisplayName("copy is a distinct object with equal state")
        void equalState() {
            DocumentTemplate copy = master.copy();
            assertNotSame(master, copy);
            assertEquals(master.subject(), copy.subject());
            assertEquals(master.body(), copy.body());
            assertEquals(master.headers(), copy.headers());
            assertEquals(1, copy.attachments().size());
            assertNotSame(master.attachments().get(0), copy.attachments().get(0));
        }

        @Test
        @DisplayName("changing fields, headers and attachments of the copy leaves the original intact")
        void copyMutationDoesNotLeak() {
            DocumentTemplate copy = master.copy();
            copy.subject("Changed").body("Changed").header("X-Campaign", "other").header("X-New", "1");
            copy.attach(new Attachment("b.txt", new byte[0]));
            copy.attachments().get(0).rename("renamed.txt");
            copy.attachments().get(0).replaceContent(new byte[] {9});

            assertEquals("Hello {{name}}", master.subject());
            assertEquals("Body for {{name}}", master.body());
            assertEquals(Map.of("X-Campaign", "welcome"), master.headers());
            assertEquals(1, master.attachments().size());
            assertEquals("a.txt", master.attachments().get(0).fileName());
            assertArrayEquals(new byte[] {1, 2, 3}, master.attachments().get(0).content());
        }

        @Test
        @DisplayName("changing the original after copying does not affect the copy")
        void originalMutationDoesNotLeak() {
            DocumentTemplate copy = master.copy();
            master.attachments().get(0).replaceContent(new byte[] {7});
            master.header("X-Late", "1");
            assertArrayEquals(new byte[] {1, 2, 3}, copy.attachments().get(0).content());
            assertTrue(!copy.headers().containsKey("X-Late"));
        }

        @Test
        @DisplayName("exposed collections are read-only and attachment bytes are defensive copies")
        void readOnlyViews() {
            assertThrows(UnsupportedOperationException.class, () -> master.headers().put("a", "b"));
            assertThrows(UnsupportedOperationException.class, () -> master.attachments().clear());
            master.attachments().get(0).content()[0] = 99;
            assertEquals(1, master.attachments().get(0).content()[0]);
        }
    }

    @Nested
    @DisplayName("rendering")
    class Rendering {

        @Test
        @DisplayName("replaces placeholders in a copy and leaves the template untouched")
        void render() {
            DocumentTemplate out = master.render(Map.of("name", "Ada"));
            assertEquals("Hello Ada", out.subject());
            assertEquals("Body for Ada", out.body());
            assertEquals("Hello {{name}}", master.subject());
        }

        @Test
        @DisplayName("missing placeholder value fails clearly")
        void missing() {
            var ex = assertThrows(IllegalArgumentException.class, () -> master.render(Map.of()));
            assertTrue(ex.getMessage().contains("name"));
        }
    }

    @Nested
    @DisplayName("TemplateRegistry")
    class Registry {

        @Test
        @DisplayName("hands out independent copies on every create")
        void independentCopies() {
            TemplateRegistry registry = new TemplateRegistry();
            registry.register("welcome", master);

            DocumentTemplate first = registry.create("welcome");
            first.subject("Mutated");
            first.attachments().get(0).replaceContent(new byte[] {5});

            DocumentTemplate second = registry.create("welcome");
            assertNotSame(first, second);
            assertEquals("Hello {{name}}", second.subject());
            assertArrayEquals(new byte[] {1, 2, 3}, second.attachments().get(0).content());
        }

        @Test
        @DisplayName("mutating the registered instance afterwards does not alter the stored master")
        void registrantCannotCorruptMaster() {
            TemplateRegistry registry = new TemplateRegistry();
            registry.register("welcome", master);
            master.subject("Hijacked");
            assertEquals("Hello {{name}}", registry.create("welcome").subject());
        }

        @Test
        @DisplayName("rejects duplicates, unknown keys and nulls")
        void validation() {
            TemplateRegistry registry = new TemplateRegistry();
            registry.register("a", master);
            assertEquals(Set.of("a"), registry.keys());
            assertThrows(IllegalStateException.class, () -> registry.register("a", master));
            assertThrows(IllegalArgumentException.class, () -> registry.create("nope"));
            assertThrows(NullPointerException.class, () -> registry.register(null, master));
            assertThrows(NullPointerException.class, () -> registry.register("b", null));
            assertThrows(NullPointerException.class, () -> registry.create(null));
        }
    }
}
