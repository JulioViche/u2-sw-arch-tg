---
title: Git Commit Conventions and Workflow
type: guideline
tags:
  - git
  - conventional-commits
  - standards
  - workflow
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Git Conventions
  - Conventional Commits Guide
---

# Git Commit Conventions and Workflow

## 1. Overview
All commits in this repository must strictly adhere to the **Conventional Commits** specification (v1.0.0) standard on GitHub. Commit messages must be written in **English** and logically grouped by specific purpose.

---

## 2. Commit Message Structure

```text
<type>(<scope>): <short description in imperative mood>

[optional body explaining 'why' and context]

[optional footer(s), e.g., breaking changes or issue references]
```

### 2.1 Types
* **`feat`**: A new feature, implementation, or endpoint.
* **`fix`**: A bug fix or defect correction.
* **`docs`**: Documentation changes only (e.g., in `vault/`, `README.md`, `AGENTS.md`).
* **`refactor`**: Code changes that neither fix a bug nor add a feature.
* **`perf`**: Performance improvement code changes.
* **`chore`**: Maintenance tasks, `.gitignore` updates, dependency updates, cleanup scripts.
* **`test`**: Adding missing tests or correcting existing tests.
* **`style`**: Changes that do not affect the meaning of the code (formatting, indentation, whitespace).

### 2.2 Scopes
Common scopes in this repository:
* `vault`: Changes within the Obsidian knowledge vault (`vault/`).
* `examples`: Changes within the reference implementations (`examples/`).
* `soap-java`: Changes specific to SOAP Java services or clients.
* `soap-dotnet`: Changes specific to SOAP .NET / WCF services or clients.
* `restful-java`: Changes specific to RESTful Java / JAX-RS services or clients.
* `restful-dotnet`: Changes specific to RESTful .NET / Web API services or clients.
* `repo`: Root-level configuration, `README.md`, `AGENTS.md`.
* `git`: Version control configuration (`.gitignore`, hooks).

---

## 3. Grouping Changes by Purpose

> [!IMPORTANT]
> Never create omnibus commits mixing unrelated changes (e.g., do not commit `.gitignore` updates, vault documentation, and example code changes in a single commit).

Always stage files selectively (`git add <specific-files>`) to craft atomic commits:
* **Step 1**: Group infrastructure / build settings (`chore(git): ...`).
* **Step 2**: Group documentation / knowledge base changes (`docs(vault): ...`).
* **Step 3**: Group code features or reference implementations (`feat(examples): ...`).
* **Step 4**: Group repository metadata (`docs(repo): ...`).

### 3.1 Examples
* `chore(git): configure gitignore for multi-stack build artifacts`
* `docs(vault): initialize obsidian knowledge base and guidelines`
* `feat(examples): add cleaned multi-tier reference implementations for eurekabank`
* `docs(repo): add root README and AGENTS specification`

---

## 4. Related Notes
- [Vault Index / MOC](../index.md)
- [Agent Context Guidelines](./agent-context-rules.md)
- [Git Versioning Strategy](../02-architecture/git-versioning-strategy.md)
