---
title: Examples Acquisition and Sourcing Process
type: provenance
tags:
  - drive
  - acquisition
  - eurekabank
  - ingestion
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Examples Acquisition
  - Ingestion Log
---

# Examples Acquisition and Sourcing Process

## 1. Overview
This note documents the automated exploration, selection criteria, and extraction pipeline used to acquire the EurekaBank reference implementations stored in `examples/`.

---

## 2. Source Origin
* **Drive Root Folder**: `03. SOA_BDDLOCAL   EUREKABANK`
* **Drive Folder ID**: `1eSFv6cu8w0GvqrYpfMe_dRj8JFZ_tUfC`
* **Direct Drive URL**: [03. SOA_BDDLOCAL EUREKABANK](https://drive.google.com/drive/folders/1eSFv6cu8w0GvqrYpfMe_dRj8JFZ_tUfC)

---

## 3. Exploration Pipeline

```mermaid
flowchart TD
    Root["Drive Root: 03. SOA_BDDLOCAL EUREKABANK"] --> Cat1["01. SOAP_JAVA"]
    Root --> Cat2["02. SOAP_DOTNET"]
    Root --> Cat3["03. RESTFUL_JAVA"]
    Root --> Cat4["04. RESTFUL_DOTNET"]
    
    Cat1 --> P1["03. PROYECTOS"]
    Cat2 --> P2["03. PROYECTOS"]
    Cat3 --> P3["03. PROYECTOS"]
    Cat4 --> P4["03. PROYECTOS"]
    
    P1 --> Eval["Selection: GR01 (NRC 26754, Score 20.0)"]
    P2 --> Eval
    P3 --> Eval
    P4 --> Eval
    
    Eval --> Download["Automated Download & Decompression"]
    Download --> ExamplesDir["Target: examples/"]
```

### 3.1 Category Traversal
The drive directory contains four primary technology branches:
1. `01. SOAP_JAVA` (Folder ID: `1GZNYTJ63-0VcFuTuJQKi39z_K09PI5FU`)
2. `02. SOAP_DOTNET` (Folder ID: `1vza8I735MUW1sH1WbBHEY7tyCBu5EqLr`)
3. `03. RESTFUL_JAVA` (Folder ID: `1kpYmgAB875_dJQRhuISyH_VywncXl1TH`)
4. `04. RESTFUL_DOTNET` (Folder ID: `1ahyYfUms73EknE0NonpWEd2TxXzpBUac`)

### 3.2 Selection Criteria
Candidate project submissions across terms (`PAO202451`, `PAO202551`, `PAO202650`) were inspected. **Group 01 (GR01)** from `PAO202551` (NRC 26754) was selected based on:
* **Academic Evaluation**: Explicitly marked with the top grade (**20.0 / 20.0**) on `TI1.3 RESTFULL_JAVA_BDD_GR01`.
* **Architectural Completeness**: Uniformly implemented all 6 required architectural tiers across all four technology stacks (Server, Console Client, Desktop Client, Mobile Client, Web Client, and Database DDL/DML scripts).

---

## 4. Ingestion and Extraction Workflow

1. **Chunked Download**:
   - Streamed binary archives directly using Google Drive content delivery endpoints (`drive.usercontent.google.com/download`).
2. **Decompression**:
   - Extracted multi-tier project trees using `tar.exe` (libarchive engine).
3. **Transient Cleanup**:
   - Deleted archive files (`*.rar`) immediately post-extraction to keep the workspace clean.

---

## 5. Related Notes
- [Vault Index / MOC](../index.md)
- [Examples Inventory](./examples-inventory.md)
- [Git Versioning Strategy](../02-architecture/git-versioning-strategy.md)
- [Agent Context Guidelines](../01-governance/agent-context-rules.md)
