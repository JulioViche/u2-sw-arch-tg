---
title: Git Versioning Strategy for Reference Examples
type: architectural-decision
tags:
  - git
  - gitignore
  - architecture
  - repository-management
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Git Strategy
  - Examples Versioning
---

# Git Versioning Strategy for Reference Examples

## 1. Problem Statement
> *Is it prudent to keep `examples/` in `.gitignore`, or should it be versioned in Git to prevent losing the examples?*

---

## 2. Technical Evaluation & Audit

Prior to cleanup, an audit of the raw decompressed student packages revealed:
* **Initial Size**: ~172.08 MB
* **Binary Overhead**:
  - `261` compiled libraries (`.dll`)
  - `78` Java runtime libraries (`.jar`)
  - `71` compiled Java classes (`.class`)
  - `71` nested duplicate archives (`.zip`)
  - `19` debug symbol files (`.pdb`)
  - `15` executables (`.exe`)
  - `2` web application archives (`.war`)
  - Multiple IDE and build system caches (`.vs/`, `.gradle/`, `bin/`, `obj/`)

> [!WARNING]
> Versioning raw binary dependencies causes permanent Git history bloat, risks exceeding GitHub's 100 MB per-file push limit, and triggers constant merge conflicts during local development.

---

## 3. Evaluated Alternatives

| Strategy | Pros | Cons | Decision |
| :--- | :--- | :--- | :--- |
| **1. Complete `.gitignore` Ignorance** | Zero repository weight; instant clone speed. | Fragile; depends entirely on external cloud storage links remaining accessible. | Rejected. |
| **2. Clean Source Tracking** | 100% of the code is permanently preserved in Git; repo size reduced to **9.18 MB**; no external dependencies needed for future clones. | Requires a one-time binary purge script. | **Adopted & Implemented** |
| **3. Git Large File Storage (LFS)** | Preserves exact byte-for-byte binary archives. | Requires LFS installation; subject to strict monthly bandwidth limits on free Git remotes. | Rejected. |

---

## 4. Implementation Details

### 4.1 Purge Execution
* **Removed Directories (86)**: `bin/`, `obj/`, `target/`, `build/`, `dist/`, `packages/`, `.vs/`, `.gradle/`.
* **Removed Binaries (616)**: All `.dll`, `.exe`, `.jar`, `.class`, `.pdb`, `.zip`, `.rar`.
* **Space Reclaimed**: **~162.90 MB**.
* **Cleaned Workspace**: **9.18 MB**.

### 4.2 Preserved Source Footprint
* `716` C# classes (`.cs`)
* `203` Blazor / Razor components (`.razor`)
* `137` JSON configs (`.json`)
* `71` Java classes and DAOs (`.java`)
* `55` C# project files (`.csproj`)
* `36` XAML UI definitions (`.xaml`)
* `18` Visual Studio solutions (`.slnx`)
* `10` SQL initialization scripts (`.sql`)
* `9` WSDL / XSD contracts (`.wsdl`, `.xsd`)

### 4.3 Gitignore Configuration
The root `.gitignore` now ignores build outputs dynamically while tracking source code:

```gitignore
# Build Artifacts
[Bb]in/
[Oo]bj/
[Bb]uild/
[Dd]ist/
[Tt]arget/
*.dll
*.exe
*.class
*.jar
*.war

# IDE Caches
.vs/
.idea/
.gradle/
*.suo
*.user
```

---

## 5. Related Notes
- [Vault Index / MOC](../index.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Examples Acquisition](../05-reference/examples-acquisition.md)
- [Agent Context Guidelines](../01-governance/agent-context-rules.md)
