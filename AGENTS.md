# Instructions for AI Coding Agents

Before making any change in this repository:

1. Read `docs/AGENTIC_AI_BUILD_SPEC.md` completely. It is the product and implementation specification for HireFlow.
2. Inspect the current codebase and verify what is implemented. The specification distinguishes the existing baseline from planned features.
3. Follow the Agentic AI Execution Protocol and phased roadmap in that document.
4. Preserve existing authentication, JWT, Google OAuth2, role names, API contracts, and working behavior unless the owner explicitly approves a change.
5. Work on one phase/task at a time. Do not proceed to the next phase without reporting evidence and receiving approval where requested.
6. Add tests for business rules, authorization, ownership, and error cases. Report exact commands and results.
7. Never claim that a feature, file, test, or database change exists unless you have verified it.

Do not rebuild the application from scratch. Do not introduce microservices, a modular monolith, Flyway, or Liquibase without explicit approval. Keep the existing conventional Spring MVC layered architecture.
