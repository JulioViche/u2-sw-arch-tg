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

## 2. Running the Servers

Run the [`justfile`](./justfile) commands from the repository root on Windows. They require `just` and PowerShell 7 (`pwsh`). Cloud access also requires AWS CLI, Session Manager Plugin, and an AWS profile named `eureka`; see the [cloud access guide](./workspace/docs/acceso-companero-bddnube.md).

The server script expects Payara, NetBeans, and Visual Studio at the paths configured in [`levantar-servidores.ps1`](./workspace/scripts/infra/levantar-servidores.ps1), including in background mode. Java builds also require the configured JDK and Maven; Maven runs offline and skips tests. For .NET, the SDK and `sqlcmd` on `PATH` are needed. Review the configured paths when using another computer.

```powershell
just --list     # List the available commands
just estado     # Check EC2, tunnels, and servers
just up         # Start all servers that are not already responding
just estado     # Check the result
```

When a selected server is down, `just up` checks its database connection and, if necessary, starts the EC2 instance and opens the tunnels. It leaves servers that already respond untouched and does not start clients. If the servers are already running but their tunnels have expired, use `just db` to reopen them.

Select servers by workshop number or by the `java` and `dotnet` groups:

| Selector | Workshop |
| :--- | :--- |
| `21` | TG.2.1 · SOAP Java |
| `22` | TG.2.2 · SOAP .NET |
| `23` | TG.2.3 · REST Java |
| `24` | TG.2.4 · REST .NET |

```powershell
just up 21 24       # Start selected servers
just up java        # Start both Java servers
just up-bg dotnet   # Start .NET servers in the background without opening the IDE
just restart 23     # Restart REST Java even if it is already running
just down 22        # Stop SOAP .NET
just down           # Stop all four servers
```

`up`, `up-bg`, `restart`, and `down` accept the same selectors; with no arguments they select all four servers. Restarting either Java server restarts the shared Payara domain and temporarily interrupts the other Java server. `down` removes the selected Java applications and stops the selected .NET processes, but leaves Payara and the cloud connection running. Background .NET logs are in `%TEMP%\eurekabank-servidores`.

```powershell
just db         # Start EC2, open tunnels, and configure connection variables
just db-off     # Close local tunnels; leave EC2 running
just ec2-off    # Close local tunnels and stop the shared EC2 instance
just unterm     # Start the Unterm server in the background if needed
```

`just db` reopens the MySQL (`127.0.0.1:13306`) and SQL Server (`127.0.0.1:11433`) tunnels, interrupting connections that use them. It reads credentials from AWS Secrets Manager and saves `EUREKABANK_*` variables in the Windows user environment. After the first setup, restart any already open IDEs and Payara so they inherit the variables. At the end of a session, use `just down` followed by `just db-off`. Only the account owner should use `just ec2-off`, after coordinating with anyone sharing the database. `just unterm` requires `unterm-cli` and `unterm-core`.

---

## 3. Reference Implementations

All reference solutions inside [`examples/`](./examples/) follow a standardized 6-tier architecture (`01 SERVIDOR`, `02 CLICON`, `02 CLIESC`, `02 CLIMOV`, `02 CLIWEB`, and `03 BDD`):

| Technology | Category Folder | Protocol & Framework | Evaluated Score |
| :--- | :--- | :--- | :--- |
| **Java SOAP** | [`examples/soap-java`](./examples/soap-java) | JAX-WS / Metro / JDBC | Baseline standard |
| **.NET SOAP** | [`examples/soap-dotnet`](./examples/soap-dotnet) | WCF (Windows Communication Foundation) | Baseline standard |
| **Java RESTful** | [`examples/restful-java`](./examples/restful-java) | JAX-RS / Jersey / JSON | **20.0 / 20.0** |
| **.NET RESTful** | [`examples/restful-dotnet`](./examples/restful-dotnet) | ASP.NET Web API / HttpClient | Baseline standard |

For complete metadata and origin Google Drive links, consult [`vault/05-reference/examples-inventory.md`](./vault/05-reference/examples-inventory.md).

---

## 4. Using the Knowledge Vault with Obsidian

The `vault/` directory is designed to be opened directly in **Obsidian**:

1. Launch Obsidian.
2. Select **"Open folder as vault"**.
3. Choose the [`vault/`](./vault/) folder of this repository.
4. Open [`index.md`](./vault/index.md) to explore the interactive Map of Content and Graph View.

---

## 5. Git Commit Standards

Commits in this repository follow the **GitHub Conventional Commits** standard written in English:

```text
<type>(<scope>): <description>
```

Common types: `feat`, `fix`, `docs`, `refactor`, `chore`. Changes must be grouped logically by intent. For complete details, see [`vault/01-governance/git-conventions.md`](./vault/01-governance/git-conventions.md).
