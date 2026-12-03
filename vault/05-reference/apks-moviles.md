---
title: Guide to Mobile APK Deliverables
type: reference
tags:
  - mobile
  - android
  - maui
  - apks
  - deliverable
created: 2026-11-04
updated: 2026-11-04
aliases:
  - Mobile APKs Guide
  - APKs Moviles
---

# Guía de Ubicación e Instalación de APKs Móviles (EurekaBank)

Este documento detalla la **ubicación exacta**, rutas del sistema, comandos de compilación y conectividad inteligente para los paquetes ejecutables Android (**APK**) de las **4 variantes** transaccionales de **EurekaBank (Grupo 09 - NRC 36884)**.

---

## 1. Tabla de Archivos APK Generados (Las 4 Variantes)

| Variante | Protocolo | Plataforma Móvil | Archivo APK | Tamaño | Ruta Relativa |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TG.1.1** | **SOAP** | Java Nativo | `app-soap-debug.apk` | ~3.38 MB | `TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09/04. CLIMOV/APK/app-soap-debug.apk` |
| **TG.1.2** | **SOAP** | **.NET MAUI** | `app-soap-maui-signed.apk` | ~29.02 MB | `TG.1.2. PAO202651_SOAP_DOTNET_CONBDD_NRC36884_GR09/04. CLIMOV/APK/app-soap-maui-signed.apk` |
| **TG.1.3** | **RESTful** | Java Nativo | `app-restful-debug.apk` | ~3.38 MB | `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/04. CLIMOV/APK/app-restful-debug.apk` |
| **TG.1.4** | **RESTful** | **.NET MAUI** | `app-restful-maui-signed.apk` | ~28.86 MB | `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/04. CLIMOV/APK/app-restful-maui-signed.apk` |

---

## 2. Rutas Absolutas en el Sistema (Windows)

Puedes copiar y pegar estas rutas directamente en el Explorador de Archivos de Windows:

### A. Cliente Móvil SOAP Java (TG.1.1)
- **Carpeta de entrega:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV\APK`
- **Archivo ejecutable APK:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV\APK\app-soap-debug.apk`

### B. Cliente Móvil SOAP .NET MAUI (TG.1.2)
- **Carpeta de entrega:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.2. PAO202651_SOAP_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV\APK`
- **Archivo ejecutable APK firmado:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.2. PAO202651_SOAP_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV\APK\app-soap-maui-signed.apk`

### C. Cliente Móvil RESTful Java (TG.1.3)
- **Carpeta de entrega:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV\APK`
- **Archivo ejecutable APK:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV\APK\app-restful-debug.apk`

### D. Cliente Móvil RESTful .NET MAUI (TG.1.4)
- **Carpeta de entrega:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV\APK`
- **Archivo ejecutable APK firmado:**  
  `C:\Dev\GitHub\REPOS ARCH\u1-sw-arch-tg\TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV\APK\app-restful-maui-signed.apk`

---

## 3. Conectividad Híbrida Inteligente (Hotspot / Emulador)

Todos los APKs generados integran detección de entorno (`isEmulator` / `DeviceInfo.DeviceType`) y resolución dinámica de endpoints con fallback automático:
- **En Emulador de Android Studio / NetBeans:** Intenta automáticamente `10.0.2.2`.
- **En Celular Físico vía Mobile Hotspot de Windows:** Intenta automáticamente `192.168.137.1`.
- **En Celular Físico en la misma red Wi-Fi:** Intenta automáticamente la IP de la máquina anfitriona (`192.168.9.200`).
- **Vía Cable USB (ADB Reverse):** Intenta `127.0.0.1` (`adb reverse tcp:8080 tcp:8080` / `tcp:5080` / `tcp:5081`).

---

## 4. Comandos de Compilación

### Para Java con Gradle (TG.1.1 y TG.1.3):
```powershell
# TG.1.1 (SOAP Java):
cd "TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV"
.\gradlew.bat assembleDebug

# TG.1.3 (RESTful Java):
cd "TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. CLIMOV"
.\gradlew.bat assembleDebug
```

### Para .NET MAUI (TG.1.2 y TG.1.4):
```powershell
# TG.1.2 (SOAP .NET MAUI):
cd "TG.1.2. PAO202651_SOAP_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV"
dotnet build -f net10.0-android -c Debug -p:AndroidPackageFormats=apk

# TG.1.4 (RESTful .NET MAUI):
cd "TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09\04. CLIMOV"
dotnet build -f net10.0-android -c Debug -p:AndroidPackageFormats=apk
```

