---
description: Targeted code review (thread safety, performance, Matrix spec, compatibility, memory)
argument-hint: <file, class or package>
---

Based on `ai-review.md`:

Analyze this component: $ARGUMENTS

Read the relevant code as well as the contracts it implements or consumes (`JsonCodec`, `HttpTransport`, `MatrixAuthenticationProvider`…).

Only identify:

- thread safety issues
- performance issues
- Matrix specification violations
- future compatibility issues
- memory consumption issues
- non-English content (identifiers, Javadoc, comments, messages)

Do not include any remark about style, formatting or minor naming.

For each issue, provide:

1. **Location**: `file:line`
2. **Category**: one of the categories above
3. **Severity**: blocker / major / minor
4. **Scenario**: the concrete conditions that trigger the issue
5. **Reference**: Matrix spec section (for a protocol violation)
6. **Fix direction**: one or two sentences, without rewriting the code

Sort issues from most to least severe. Do not mention a category that has no issue.

Write the review in English.
