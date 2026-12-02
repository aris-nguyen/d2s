package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

import java.util.Map;

/** Demo: a discount rule loaded from text and evaluated against orders. */
public class InterpreterMain {

    public static void main(String[] args) {
        RuleExpression rule = new RuleParser()
                .parse("(amount > 100 AND customerType == \"VIP\") OR isFirstOrder == true");

        record Case(String name, Map<String, Object> facts) { }
        for (Case c : new Case[] {
                new Case("Regular small order", Map.of("amount", 50.0, "customerType", "REGULAR", "isFirstOrder", false)),
                new Case("VIP big order", Map.of("amount", 250.0, "customerType", "VIP", "isFirstOrder", false)),
                new Case("First order", Map.of("amount", 30.0, "customerType", "REGULAR", "isFirstOrder", true))}) {
            System.out.println(c.name() + " eligible: " + rule.interpret(new OrderQueryContext(c.facts())));
        }
    }
}
