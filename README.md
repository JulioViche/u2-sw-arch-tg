# EurekaBank SOA & Web Services Architecture (`u2-sw-arch`)

This repository serves as the Unidad 2 workspace and knowledge base based on the **EurekaBank** banking system (**Service-Oriented Architecture (SOA)** and **RESTful Web Services**).

| Parameter | Academic Detail |
| :--- | :--- |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Course** | Arquitectura de Software |
| **Unit** | Unidad 2 (base desde Unidad 1 — Arquitecturas Basadas en Servicios Web) |
| **Modality** | Trabajo Grupal (TG.2) — EurekaBank `BDDNUBE` (AWS) |
| **Period** | PAO 2026-51 |
| **NRC** | 36884 |
| **Group** | GR09 (Grupo 9) |
| **Authors** | Julio Enrique Viche Castillo · Gabriel Omar Murillo Medina |

---

## 1. Quick Navigation

* 🧠 [**Knowledge Vault (`vault/index.md`)**](./vault/index.md): Interconnected Obsidian-compatible knowledge base containing domain models, stack guides, and architectural decision records.
* 🤖 [**Agent Guidelines (`AGENTS.md`)**](./AGENTS.md): Operational instructions and behavioral constraints for AI coding assistants.
* 💻 [**Reference Implementations (`examples/`)**](./examples/): Sanitized, multi-tier reference projects covering both Java and .NET ecosystems.
* [**Verificación REST en AWS**](./workspace/docs/workflows/eurekabank-rest-bddnube.md): Estado de TG.2.3 y TG.2.4, requisitos de conexión y prueba de lectura.

---

## 2. Reference Implementations

All reference solutions inside [`examples/`](./examples/) follow a standardized 6-tier architecture (`01 SERVIDOR`, `02 CLICON`, `02 CLIESC`, `02 CLIMOV`, `02 CLIWEB`, and `03 BDD`):

| Technology | Category Folder | Protocol & Framework | Evaluated Score |
| :--- | :--- | :--- | :--- |
| **Java SOAP** | [`examples/soap-java`](./examples/soap-java) | JAX-WS / Metro / JDBC | Baseline standard |
| **.NET SOAP** | [`examples/soap-dotnet`](./examples/soap-dotnet) | WCF (Windows Communication Foundation) | Baseline standard |
| **Java RESTful** | [`examples/restful-java`](./examples/restful-java) | JAX-RS / Jersey / JSON | **20.0 / 20.0** |
| **.NET RESTful** | [`examples/restful-dotnet`](./examples/restful-dotnet) | ASP.NET Web API / HttpClient | Baseline standard |

For complete metadata and origin Google Drive links, consult [`vault/05-reference/examples-inventory.md`](./vault/05-reference/examples-inventory.md).

---

## 3. Using the Knowledge Vault with Obsidian

The `vault/` directory is designed to be opened directly in **Obsidian**:

1. Launch Obsidian.
2. Select **"Open folder as vault"**.
3. Choose the [`vault/`](./vault/) folder of this repository.
4. Open [`index.md`](./vault/index.md) to explore the interactive Map of Content and Graph View.

---

## 4. Git Commit Standards

Commits in this repository follow the **GitHub Conventional Commits** standard written in English:

```text
<type>(<scope>): <description>
```

Common types: `feat`, `fix`, `docs`, `refactor`, `chore`. Changes must be grouped logically by intent. For complete details, see [`vault/01-governance/git-conventions.md`](./vault/01-governance/git-conventions.md).
