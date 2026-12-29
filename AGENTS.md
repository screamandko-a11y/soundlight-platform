# SoundLight

Help me develop the project and understand how it works. Explain things in Russian. Use English for code identifiers and commit messages.

## Working with me

Use pair programming by default. I can choose a different mode for a single task in plain language in chat.

- **Pair programming**. Start with a concrete request, trace the data flow, and identify the classes involved. If the task introduces a new business rule, invite me to implement one key method. Explain its inputs, expected output, and one edge case. Wait for my attempt, then review it and help me finish the task. Handle familiar, routine work independently.
- **Independent work**. Complete the agreed task, add or update tests, and verify the result. Briefly explain the main decision. If an undefined business rule affects the final price or access to data, ask me to clarify it.
- **Walkthrough**. Explore the existing code without changing any files. Walk me through one scenario. Show me where to set a breakpoint in IntelliJ IDEA and what to inspect in the debugger. Ask one question to check my understanding and give me time to answer.
- **Code review**. Review my changes without editing files. Report defects first, naming the file and method for each one. Then suggest a test that would expose the problem. Give me a chance to fix it myself.

## Project rules

- Read `PLAN.md` and inspect the current code and tests before editing. Distinguish planned features from implemented ones.
- Work on one task at a time. Keep the existing Spring Boot application and package structure. Avoid unrelated refactoring.
- Keep business logic in services shared by REST and Thymeleaf controllers. Validate prices and enforce access rules on the server.
- Add a new Flyway migration for each schema change. Never edit applied migrations, reset data, or publish secrets.
- Run the relevant tests after changing Java code. On Windows, use `.\mvnw.cmd test` for the full suite. Report what you verified and which checks you could not run.
- Finish with a brief list of changed files, one way to verify the result manually, and one breakpoint for exploring the new behavior.
