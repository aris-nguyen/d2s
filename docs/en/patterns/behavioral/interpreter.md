# Interpreter

## 1. Real-world problem

Marketing wants to change promotion eligibility ("VIP customers with an order above 100, or any first order") without a deployment. Hard-coding each rule in Java means a release per tweak. A small rule language stored as text solves it, but then something has to parse and evaluate it.

## 2. Intent

Define a grammar for a small language as a class hierarchy, and an interpreter that evaluates sentences of that language against a context.

## 3. Structure

```mermaid
classDiagram
    class RuleExpression {
        <<sealed interface>>
        +interpret(OrderQueryContext) boolean
    }
    class And { left, right }
    class Or { left, right }
    class Not { operand }
    class Equals { attribute, expected }
    class GreaterThan { attribute, threshold }
    class LessThan { attribute, threshold }
    class OrderQueryContext {
        <<record>>
        +attribute(String) Optional
    }
    class RuleParser {
        +parse(String) RuleExpression
    }
    RuleExpression <|.. And
    RuleExpression <|.. Or
    RuleExpression <|.. Not
    RuleExpression <|.. Equals
    RuleExpression <|.. GreaterThan
    RuleExpression <|.. LessThan
    And o-- RuleExpression
    Or o-- RuleExpression
    Not o-- RuleExpression
    RuleExpression ..> OrderQueryContext
    RuleParser ..> RuleExpression : builds
```

| GoF role | Class |
|---|---|
| AbstractExpression | `RuleExpression` (sealed interface) |
| TerminalExpression | `Equals`, `GreaterThan`, `LessThan` |
| NonterminalExpression | `And`, `Or`, `Not` |
| Context | `OrderQueryContext` |
| Client (builds the tree) | `RuleParser` |

Grammar implemented by `RuleParser`, lowest to highest precedence:

```
or         := and ( "OR" and )*
and        := unary ( "AND" unary )*
unary      := "NOT" unary | "(" or ")" | comparison
comparison := IDENT ( "==" | ">" | "<" ) literal
```

## 4. Implementation walkthrough

Every expression node is a nested `record` inside the sealed `RuleExpression`, so the compiler knows the full set of node types and each node is immutable and has value equality (the tests compare whole trees with `assertEquals`):

```java
record And(RuleExpression left, RuleExpression right) implements RuleExpression {
    public boolean interpret(OrderQueryContext context) {
        return left.interpret(context) && right.interpret(context);
    }
}
```

Terminal nodes read facts from the context. A missing attribute or a wrong type never throws; it evaluates to `false`:

```java
return context.attribute(attribute)
        .map(v -> v instanceof Number n && n.doubleValue() > threshold)
        .orElse(false);
```

`Equals` compares numbers as `double` (so `3` equals `3.0`) and everything else with `equals`.

`RuleParser` is a hand-written tokenizer plus recursive-descent parser. One method per grammar rule (`or`, `and`, `unary`, `comparison`) encodes precedence, so `a == true or b == true and not c < 5` parses to `Or(a, And(b, Not(c)))`. Keywords are case-insensitive. Errors throw `RuleSyntaxException` carrying the character `position()`.

## 5. Usage example

From `InterpreterMain`:

```java
RuleExpression rule = new RuleParser()
        .parse("(amount > 100 AND customerType == \"VIP\") OR isFirstOrder == true");

rule.interpret(new OrderQueryContext(
        Map.of("amount", 30.0, "customerType", "REGULAR", "isFirstOrder", true)));  // true
```

Parse once, then evaluate the same tree against many contexts.

## 6. Trade-offs and pitfalls

- Good for small, stable grammars. Every new operator means a new node type and a parser change, and large grammars become unmanageable; use a parser generator or an embedded engine instead.
- Evaluation is a tree walk, which is fine for rules but slow for hot loops; cache the parsed `RuleExpression`.
- Missing attributes silently evaluate to `false`, so `NOT (x > 5)` is `true` when `x` is absent. Decide whether that is what you want.
- Never evaluate untrusted rule text with a general scripting engine; this closed grammar is the safe alternative since it can only read attributes from the context.
- Do NOT use it when the rules are few and change with code anyway; plain Java predicates are simpler.
- Related: Composite (the tree has the same shape), Visitor (when you need many operations over the tree, such as pretty-print or optimise), Flyweight for shared terminals.

## 7. Source and tests

- Source: [`interpreter/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/)
- Demo: [`InterpreterMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/InterpreterMain.java)
- Test: [`InterpreterTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/InterpreterTest.java)

```bash
./gradlew test --tests InterpreterTest
```
