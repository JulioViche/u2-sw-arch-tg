---
title: Agent Context Guidelines and Obsidian Vault Conventions
type: guideline
tags:
  - obsidian
  - conventions
  - standards
  - agent-context
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Vault Guidelines
  - Context Rules
---

# Agent Context Guidelines and Obsidian Vault Conventions

## 1. Vault Purpose
The `vault/` directory serves as an atomic, interconnected knowledge base designed for both **AI Agents** and **Obsidian** knowledge management. It provides structured architectural blueprints, technical inventories, domain models, and decision logs.

---

## 2. Structural and Naming Standards

1. **Pure Markdown Files**:
   - Every file must have the `.md` extension.
   - Media or binary artifacts must not be placed directly in the note hierarchy; references should link to repository paths or external storage.
2. **Naming Convention**:
   - Filenames must be in **English**.
   - Filenames must use **kebab-case** format (e.g., `index.md`, `agent-context-rules.md`, `examples-inventory.md`).
3. **Obsidian & Markdown Dual Compatibility**:
   - Notes must be 100% compliant with standard GitHub Flavored Markdown (GFM) and Obsidian core features (Graph View, Backlinks, YAML Frontmatter, Callouts).

---

## 3. Note Anatomy

Each note in the vault must follow this structural layout:

### 3.1 YAML Frontmatter (Metadata)
Every note begins with a YAML frontmatter block enclosed by `---`:

```yaml
---
title: Human Readable Note Title
type: guideline | inventory | architectural-decision | moc
tags:
  - domain-tag
  - topic-tag
created: YYYY-MM-DD
updated: YYYY-MM-DD
aliases:
  - Alternative Name
---
```

### 3.2 Heading Hierarchy
- Exactly one Level 1 Heading (`#`) matching or clarifying the note topic.
- Structured subsections using Level 2 (`##`) and Level 3 (`###`).

### 3.3 Callouts (Obsidian & GFM Syntax)
Use standard callouts with square brackets:
```markdown
> [!NOTE]
> Informational context or explanation.

> [!TIP]
> Optimization or best practice.

> [!IMPORTANT]
> Critical architectural requirement.

> [!WARNING]
> Potential problem, risk, or constraint.
```

### 3.4 Cross-Linking Strategy
To maintain full compatibility between Obsidian and standard Git/Markdown renderers:
- Use explicit relative markdown paths: `[Display Text](./target-file.md)`.
- Obsidian resolves these as internal links, renders them in the **Graph View**, and populates the **Backlinks** pane, while standard Git renderers (GitHub, IDEs) keep them clickable.

---

## 4. Map of Content (MOC) Architecture
- The vault entry point is [index.md](../index.md).
- Any new topic cluster must be linked from `index.md` or from a domain-specific Map of Content note.

---

## 5. Git Commit Protocol for Agents
When working with version control, agents must strictly follow GitHub Conventional Commits written in English, grouping changes atomically by purpose. See detailed instructions in [Git Commit Conventions](./git-conventions.md).

---

## 6. Related Notes
- [Vault Index / MOC](../index.md)
- [Git Commit Conventions](./git-conventions.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Examples Acquisition](../05-reference/examples-acquisition.md)
- [Git Versioning Strategy](../02-architecture/git-versioning-strategy.md)
