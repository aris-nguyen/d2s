# Interpreter

## 1. Bài toán thực tế

Bộ phận marketing muốn đổi điều kiện khuyến mãi ("khách VIP có đơn trên 100, hoặc bất kỳ đơn đầu tiên") mà không cần deploy. Hard-code từng luật trong Java nghĩa là mỗi lần chỉnh phải release. Một ngôn ngữ luật nhỏ lưu dạng văn bản giải quyết được, nhưng cần có thứ phân tích và đánh giá nó.

## 2. Ý định (Intent)

Định nghĩa ngữ pháp của một ngôn ngữ nhỏ bằng một hệ class, cùng bộ interpreter để đánh giá các câu của ngôn ngữ đó trên một context.

## 3. Cấu trúc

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

| Vai trò GoF | Class |
|---|---|
| AbstractExpression | `RuleExpression` (sealed interface) |
| TerminalExpression | `Equals`, `GreaterThan`, `LessThan` |
| NonterminalExpression | `And`, `Or`, `Not` |
| Context | `OrderQueryContext` |
| Client (dựng cây) | `RuleParser` |

Ngữ pháp `RuleParser` cài đặt, từ độ ưu tiên thấp đến cao:

```
or         := and ( "OR" and )*
and        := unary ( "AND" unary )*
unary      := "NOT" unary | "(" or ")" | comparison
comparison := IDENT ( "==" | ">" | "<" ) literal
```

## 4. Phân tích cài đặt

Mỗi node biểu thức là một `record` lồng trong sealed interface `RuleExpression`, nên compiler biết đủ tập node, mỗi node bất biến và có so sánh theo giá trị (test so sánh nguyên cả cây bằng `assertEquals`):

```java
record And(RuleExpression left, RuleExpression right) implements RuleExpression {
    public boolean interpret(OrderQueryContext context) {
        return left.interpret(context) && right.interpret(context);
    }
}
```

Node terminal đọc dữ kiện từ context. Thiếu thuộc tính hoặc sai kiểu không ném lỗi mà cho kết quả `false`:

```java
return context.attribute(attribute)
        .map(v -> v instanceof Number n && n.doubleValue() > threshold)
        .orElse(false);
```

`Equals` so sánh số dưới dạng `double` (nên `3` bằng `3.0`), các kiểu khác dùng `equals`.

`RuleParser` gồm tokenizer viết tay và bộ parse đệ quy xuống (recursive descent). Mỗi quy tắc ngữ pháp là một phương thức (`or`, `and`, `unary`, `comparison`) và thứ tự gọi mã hóa độ ưu tiên, nên `a == true or b == true and not c < 5` thành `Or(a, And(b, Not(c)))`. Từ khóa không phân biệt hoa thường. Lỗi ném `RuleSyntaxException` kèm `position()` của ký tự.

## 5. Ví dụ sử dụng

Từ `InterpreterMain`:

```java
RuleExpression rule = new RuleParser()
        .parse("(amount > 100 AND customerType == \"VIP\") OR isFirstOrder == true");

rule.interpret(new OrderQueryContext(
        Map.of("amount", 30.0, "customerType", "REGULAR", "isFirstOrder", true)));  // true
```

Parse một lần, sau đó đánh giá cùng một cây với nhiều context.

## 6. Đánh đổi, cạm bẫy

- Phù hợp với ngữ pháp nhỏ, ổn định. Mỗi toán tử mới cần thêm loại node và sửa parser; ngữ pháp lớn sẽ khó quản lý, khi đó hãy dùng parser generator hoặc engine nhúng.
- Đánh giá là duyệt cây, ổn cho luật nhưng chậm trong vòng lặp nóng; hãy cache `RuleExpression` đã parse.
- Thuộc tính thiếu cho kết quả `false`, nên `NOT (x > 5)` là `true` khi không có `x`. Hãy cân nhắc đó có phải điều bạn muốn.
- Đừng đánh giá văn bản luật không tin cậy bằng script engine tổng quát; ngữ pháp đóng này an toàn hơn vì chỉ đọc được thuộc tính từ context.
- KHÔNG dùng khi luật ít và vốn thay đổi cùng code; Predicate Java thuần đơn giản hơn.
- Liên quan: Composite (cây cùng hình dạng), Visitor (khi cần nhiều phép xử lý trên cây như in đẹp, tối ưu), Flyweight cho node terminal dùng chung.

## 7. Mã nguồn và test

- Mã nguồn: [`interpreter/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/)
- Demo: [`InterpreterMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/InterpreterMain.java)
- Test: [`InterpreterTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/InterpreterTest.java)

```bash
./gradlew test --tests InterpreterTest
```
