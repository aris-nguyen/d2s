package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Recursive-descent parser turning rule text into a {@link RuleExpression} tree.
 *
 * <pre>
 * or         := and ( "OR" and )*
 * and        := unary ( "AND" unary )*
 * unary      := "NOT" unary | "(" or ")" | comparison
 * comparison := IDENT ( "==" | ">" | "&lt;" ) literal      // > and &lt; need a number
 * literal    := NUMBER | "double quoted string" | true | false
 * </pre>
 *
 * Keywords are case-insensitive; {@code NOT} binds tighter than {@code AND}, which binds tighter
 * than {@code OR}. Instances are stateless and thread-safe.
 */
public final class RuleParser {

    private enum Kind { IDENT, NUMBER, STRING, OP, LPAREN, RPAREN, END }

    private record Token(Kind kind, String text, int pos) { }

    /** @throws RuleSyntaxException when the text is not a valid rule */
    public RuleExpression parse(String text) {
        Objects.requireNonNull(text, "text");
        return new Parse(tokenize(text)).parse();
    }

    private static List<Token> tokenize(String s) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '(') {
                tokens.add(new Token(Kind.LPAREN, "(", i++));
            } else if (c == ')') {
                tokens.add(new Token(Kind.RPAREN, ")", i++));
            } else if (c == '>' || c == '<') {
                tokens.add(new Token(Kind.OP, String.valueOf(c), i++));
            } else if (c == '=') {
                if (i + 1 >= s.length() || s.charAt(i + 1) != '=') {
                    throw new RuleSyntaxException("Expected '=='", i);
                }
                tokens.add(new Token(Kind.OP, "==", i));
                i += 2;
            } else if (c == '"') {
                int end = s.indexOf('"', i + 1);
                if (end < 0) {
                    throw new RuleSyntaxException("Unterminated string", i);
                }
                tokens.add(new Token(Kind.STRING, s.substring(i + 1, end), i));
                i = end + 1;
            } else if (Character.isDigit(c) || c == '-' || c == '.') {
                int start = i++;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                    i++;
                }
                tokens.add(new Token(Kind.NUMBER, s.substring(start, i), start));
            } else if (Character.isLetter(c) || c == '_') {
                int start = i++;
                while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
                    i++;
                }
                tokens.add(new Token(Kind.IDENT, s.substring(start, i), start));
            } else {
                throw new RuleSyntaxException("Unexpected character '" + c + "'", i);
            }
        }
        tokens.add(new Token(Kind.END, "", s.length()));
        return tokens;
    }

    private static final class Parse {
        private final List<Token> tokens;
        private int index;

        Parse(List<Token> tokens) {
            this.tokens = tokens;
        }

        RuleExpression parse() {
            RuleExpression result = or();
            if (peek().kind() != Kind.END) {
                throw new RuleSyntaxException("Unexpected '" + peek().text() + "'", peek().pos());
            }
            return result;
        }

        private RuleExpression or() {
            RuleExpression left = and();
            while (isKeyword("OR")) {
                index++;
                left = new RuleExpression.Or(left, and());
            }
            return left;
        }

        private RuleExpression and() {
            RuleExpression left = unary();
            while (isKeyword("AND")) {
                index++;
                left = new RuleExpression.And(left, unary());
            }
            return left;
        }

        private RuleExpression unary() {
            if (isKeyword("NOT")) {
                index++;
                return new RuleExpression.Not(unary());
            }
            if (peek().kind() == Kind.LPAREN) {
                index++;
                RuleExpression inner = or();
                if (peek().kind() != Kind.RPAREN) {
                    throw new RuleSyntaxException("Expected ')'", peek().pos());
                }
                index++;
                return inner;
            }
            return comparison();
        }

        private RuleExpression comparison() {
            Token attr = next();
            if (attr.kind() != Kind.IDENT) {
                throw new RuleSyntaxException("Expected attribute name", attr.pos());
            }
            Token op = next();
            if (op.kind() != Kind.OP) {
                throw new RuleSyntaxException("Expected operator", op.pos());
            }
            Token lit = next();
            return switch (op.text()) {
                case "==" -> new RuleExpression.Equals(attr.text(), literal(lit));
                case ">" -> new RuleExpression.GreaterThan(attr.text(), number(lit));
                default -> new RuleExpression.LessThan(attr.text(), number(lit));
            };
        }

        private static Object literal(Token t) {
            return switch (t.kind()) {
                case NUMBER -> number(t);
                case STRING -> t.text();
                case IDENT -> {
                    if (t.text().equalsIgnoreCase("true")) {
                        yield Boolean.TRUE;
                    }
                    if (t.text().equalsIgnoreCase("false")) {
                        yield Boolean.FALSE;
                    }
                    throw new RuleSyntaxException("Expected literal", t.pos());
                }
                default -> throw new RuleSyntaxException("Expected literal", t.pos());
            };
        }

        private static double number(Token t) {
            if (t.kind() != Kind.NUMBER) {
                throw new RuleSyntaxException("Expected number", t.pos());
            }
            try {
                return Double.parseDouble(t.text());
            } catch (NumberFormatException e) {
                throw new RuleSyntaxException("Invalid number '" + t.text() + "'", t.pos());
            }
        }

        private boolean isKeyword(String word) {
            return peek().kind() == Kind.IDENT && peek().text().equalsIgnoreCase(word);
        }

        private Token peek() {
            return tokens.get(index);
        }

        private Token next() {
            Token t = tokens.get(index);
            if (t.kind() != Kind.END) {
                index++;
            }
            return t;
        }
    }
}
