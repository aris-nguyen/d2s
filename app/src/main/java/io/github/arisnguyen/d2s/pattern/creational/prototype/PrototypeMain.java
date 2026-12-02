package io.github.arisnguyen.d2s.pattern.creational.prototype;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Demo: personalising copies of a registered welcome template without touching the master. */
public final class PrototypeMain {

    private PrototypeMain() {
    }

    public static void main(String[] args) {
        TemplateRegistry registry = new TemplateRegistry();
        registry.register("welcome", new DocumentTemplate("Welcome, {{name}}!", "Hi {{name}}, thanks for joining {{product}}.")
                .header("X-Campaign", "onboarding")
                .attach(new Attachment("guide.pdf", "PDF-BYTES".getBytes(StandardCharsets.UTF_8))));

        DocumentTemplate forAda = registry.create("welcome").render(Map.of("name", "Ada", "product", "d2s"));
        forAda.attach(new Attachment("coupon.txt", "10% off".getBytes(StandardCharsets.UTF_8)));

        DocumentTemplate forGrace = registry.create("welcome").render(Map.of("name", "Grace", "product", "d2s"));

        System.out.println(forAda.subject() + " / attachments=" + forAda.attachments().size());
        System.out.println(forGrace.subject() + " / attachments=" + forGrace.attachments().size());
        System.out.println("Master untouched: " + registry.create("welcome").subject());
    }
}
