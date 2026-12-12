---
title: EurekaBank Knowledge Vault Index
type: moc
tags:
  - moc
  - index
  - architecture
  - eurekabank
  - soa
created: 2026-10-31
updated: 2026-11-04
aliases:
  - Vault Home
  - Map of Content
  - MOC
  - Knowledge Base Index
---

# EurekaBank Knowledge Vault Index (MOC)

Welcome to the **EurekaBank Architecture & Agent Knowledge Base**. This vault is structured as an interconnected Map of Content (MOC) optimized for both Obsidian graph exploration and AI agent context ingestion.

---

## 1. Vault Knowledge Graph

```mermaid
flowchart TD
    Index["index.md (MOC)"]

    subgraph G1["01-governance"]
        Meta["project-metadata.md"]
        AgentRules["agent-context-rules.md"]
        GitConv["git-conventions.md"]
    end

    subgraph G2["02-architecture"]
        ArchPlan["architecture-plan.md"]
        EngWorkflow["project-engineering-documentation-workflow.md"]
        StdStruct["project-standard-structure.md"]
        TiVsTg["deliverable-structure-comparison.md"]
        GitStrat["git-versioning-strategy.md"]
    end

    subgraph G3["03-deliverables"]
        DocPipe["documentation-pipeline.md"]
        SrsTpl["srs-template.md"]
        SrsVar["srs-variations.md"]
        EcudTpl["ecud-template.md"]
        TechMan["technical-manual-template.md"]
        PresTpl["presentation-template.md"]
        ShotEvidence["screenshot-evidence-workflow.md"]
    end

    subgraph G4["04-projects"]
        P1["tg-1-1-soap-java.md"]
        P2["tg-1-2-soap-dotnet.md"]
        P3["tg-1-3-rest-java.md"]
        P4["tg-1-4-rest-dotnet.md"]
    end

    subgraph G5["05-reference"]
        ExInv["examples-inventory.md"]
        ExAcq["examples-acquisition.md"]
        ApkGuia["apks-moviles.md"]
    end

    Index --> G1
    Index --> G2
    Index --> EngWorkflow
    Index --> G3
    Index --> ShotEvidence
    Index --> G4
    Index --> G5

    P1 --> SrsVar
    P2 --> SrsVar
    P3 --> SrsVar
    P4 --> SrsVar
```

---

## 2. Categorized Knowledge Base Directory

### 2.1 Governance & Standards (`01-governance/`)
| Note | Type | Description |
| :--- | :--- | :--- |
| [**project-metadata.md**](./01-governance/project-metadata.md) | `metadata` | Academic context (ESPE, NRC 36884, GR09), team members, and deliverable targets. |
| [**agent-context-rules.md**](./01-governance/agent-context-rules.md) | `guideline` | Standards, frontmatter schema, callouts, and kebab-case English naming rules. |
| [**git-conventions.md**](./01-governance/git-conventions.md) | `guideline` | GitHub Conventional Commits rules, scopes, English language requirement, and grouping policy. |

### 2.2 Architecture & Design (`02-architecture/`)
| Note | Type | Description |
| :--- | :--- | :--- |
| [**architecture-plan.md**](./02-architecture/architecture-plan.md) | `plan` | 6-tier architecture blueprint, EurekaBank banking capabilities, and execution roadmap. |
| [**project-engineering-documentation-workflow.md**](./02-architecture/project-engineering-documentation-workflow.md) | `guideline` | Repeatable coding, test-first vertical slices, traceability, and continuous documentation across all four variants. |
| [**project-standard-structure.md**](./02-architecture/project-standard-structure.md) | `specification` | Detailed layer breakdown (Constants, Models, DTOs, DAL, Services, Endpoints) and multi-channel clients. |
| [**deliverable-structure-comparison.md**](./02-architecture/deliverable-structure-comparison.md) | `specification` | TI vs TG deliverable alignment: explains code-only zips vs full 5-tier ESPE academic hierarchy (`01. UML` to `05. DOCS`). |
| [**git-versioning-strategy.md**](./02-architecture/git-versioning-strategy.md) | `decision` | Audit, trade-off analysis, and rationale for versioning clean source code. |

### 2.3 Deliverables & Master Templates (`03-deliverables/`)
| Note | Type | Description |
| :--- | :--- | :--- |
| [**documentation-pipeline.md**](./03-deliverables/documentation-pipeline.md) | `guideline` | Documentation control pipeline: templates from `u1-arch`, metadata injection, and 16-document matrix. |
| [**srs-template.md**](./03-deliverables/srs-template.md) | `template` | IEEE-830 Software Requirements Specification master document. |
| [**srs-variations.md**](./03-deliverables/srs-variations.md) | `specification` | Variations matrix across SOAP/REST and Java/.NET protocols. |
| [**ecud-template.md**](./03-deliverables/ecud-template.md) | `template` | Detailed Use Cases Specification master document (CU-01 to CU-06). |
| [**technical-manual-template.md**](./03-deliverables/technical-manual-template.md) | `template` | Technical Architecture Manual and deployment guide outline. |
| [**presentation-template.md**](./03-deliverables/presentation-template.md) | `template` | 7-slide sequence outline for project defense presentation. |
| [**screenshot-evidence-workflow.md**](./03-deliverables/screenshot-evidence-workflow.md) | `guideline` | Variant-specific screenshot planning, draft placeholders, AI-assisted evidence review, and final-document checks. |

### 2.4 Project Deliverables Specifications (`04-projects/`)
| Project Deliverable | Stack | Backend Runtime | Link |
| :--- | :--- | :--- | :--- |
| **TG.1.1** | SOAP Java | JAX-WS / Metro (Tomcat 8080) | [**tg-1-1-soap-java.md**](./04-projects/tg-1-1-soap-java.md) |
| **TG.1.2** | SOAP .NET | CoreWCF / BasicHttpBinding (Kestrel 5000) | [**tg-1-2-soap-dotnet.md**](./04-projects/tg-1-2-soap-dotnet.md) |
| **TG.1.3** | RESTful Java | Jakarta REST / Jersey (Tomcat 8080) | [**tg-1-3-rest-java.md**](./04-projects/tg-1-3-rest-java.md) |
| **TG.1.4** | RESTful .NET | ASP.NET Core Web API (Kestrel 5000) | [**tg-1-4-rest-dotnet.md**](./04-projects/tg-1-4-rest-dotnet.md) |

### 2.5 Reference Implementations & Provenance (`05-reference/`)
| Note | Type | Description |
| :--- | :--- | :--- |
| [**examples-inventory.md**](./05-reference/examples-inventory.md) | `inventory` | Catalogue of all 4 project stacks, Google Drive links, IDs, and tier layout. |
| [**examples-acquisition.md**](./05-reference/examples-acquisition.md) | `provenance` | Step-by-step pipeline documenting Google Drive exploration and ingestion. |
| [**apks-moviles.md**](./05-reference/apks-moviles.md) | `reference` | Location table, build instructions, and smart hotspot connectivity for all 4 Android APKs. |
| [**mashup-workshop-guide.md**](./05-reference/mashup-workshop-guide.md) | `reference` | Tutor's Mashup workshop guide (.NET + SQL) converted to Markdown: requirements, MVC/POO design, database and practical steps. |

---

## 3. Technology Reference Quick-Links

The four reference implementations located in [`examples/`](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples) contain the full 6-tier architecture (Server, Console Client, Desktop Client, Mobile Client, Web Client, and Database):

* [**SOAP Java Implementation**](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/soap-java) — JAX-WS / Metro / JDBC MySQL.
* [**SOAP .NET Implementation**](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/soap-dotnet) — WCF / BasicHttpBinding / ADO.NET.
* [**RESTful Java Implementation**](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/restful-java) — JAX-RS / Jersey / JSON (Grade: 20.0).
* [**RESTful .NET Implementation**](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/restful-dotnet) — ASP.NET Web API / HttpClient.

---

## 4. Tags in this Vault
* `#eurekabank` — Core domain and transaction system.
* `#soa` — Service-Oriented Architecture and web services.
* `#soap` — SOAP protocol and WSDL contract specifications.
* `#restful` — REST architecture and JSON endpoints.
* `#java` — Java Enterprise implementations.
* `#dotnet` — .NET and C# implementations.
* `#architecture` — Architectural patterns and multi-tier systems.
* `#obsidian` — Vault configuration and Obsidian conventions.
