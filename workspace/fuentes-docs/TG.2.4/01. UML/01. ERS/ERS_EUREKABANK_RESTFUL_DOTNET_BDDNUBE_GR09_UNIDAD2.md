<!-- Fuente del anexo Unidad 2 del ERS (TG.2.4). Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->

<!-- destino: anexo -->

# Anexo Unidad 2: Módulos Mashup y base de datos en la nube

Este anexo amplía la especificación de EurekaBank RESTful en .NET con los requisitos de la Unidad 2: servicios Mashup (conversión monetaria, pagos con código QR, agencias y rutas, perfil y administración) y la base de datos alojada en la nube. Los casos de uso se detallan en el documento ECUD (ECUD6 a ECUD12).

## Casos de uso incorporados

![Diagrama de casos de uso de los módulos Mashup.](talleres/TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Mashup.png){ancho=6.0}

## Requisitos funcionales

Tabla: Requisitos funcionales de la Unidad 2.
| Código | Requisito | Caso de uso | ECUD |
|---|---|---|---|
| RF-11 | Convertir un monto entre monedas con la tasa de Frankfurter API sin mover dinero. | CU-11 | ECUD6 |
| RF-12 | Pagar a un comercio afiliado con su código QR, debitando y acreditando en una transacción idempotente. | CU-12 | ECUD7 |
| RF-13 | Listar los pagos QR del titular y mostrar el comprobante de una referencia propia. | CU-13 | ECUD8 |
| RF-14 | Listar agencias activas, ubicarlas en un mapa y calcular la ruta más rápida con OSRM. | CU-14 | ECUD9 |
| RF-15 | Mostrar el perfil del titular con su rol y sus cuentas activas. | CU-15 | ECUD10 |
| RF-16 | Permitir al rol ADMIN registrar comercios y emitir códigos QR. | CU-16 | ECUD11 |
| RF-17 | Permitir al rol ADMIN registrar clientes con su primera cuenta y una credencial PBKDF2. | CU-17 | ECUD12 |

## Requisitos no funcionales

Tabla: Requisitos no funcionales de la Unidad 2.
| Código | Atributo | Criterio |
|---|---|---|
| RNF-U2-01 | Base de datos en la nube | SQL Server en AWS (SQL Server en una instancia Amazon EC2), accesible desde el equipo de desarrollo solo mediante túnel de Session Manager. |
| RNF-U2-02 | Configuración protegida | Cadena de conexión y credenciales en variables de entorno; ninguna en el código fuente ni en los documentos. |
| RNF-U2-03 | Tolerancia a servicios externos | Si Frankfurter u OSRM fallan, el cliente muestra un error claro y no altera datos bancarios. |
| RNF-U2-04 | Pagos sin duplicados | Cada pago QR lleva una clave de idempotencia única en PagoQR. |
| RNF-U2-05 | Autorización por rol | El API REST exige el rol ADMIN para las operaciones de administración. |

## Interfaces externas

Tabla: Interfaces externas de la Unidad 2.
| Interfaz | Uso |
|---|---|
| Frankfurter API | Tasa de cambio de referencia consultada por el servidor. |
| OpenStreetMap, Leaflet y OSRM | Mapa de agencias, tiempos y rutas en los clientes web y móvil. |
| QRCoder y qrcode.js | Generación y lectura de códigos QR. |

## Extensión del modelo de datos

Las migraciones Mashup agregan Agencia, Establecimiento, CodigoQR y PagoQR, además de SolicitudPagoQR, y el rol de Credenciales (vch_rol).

![Modelo físico de las tablas Mashup.](talleres/TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer_08_Mashup.png){ancho=6.0}

## Trazabilidad

Tabla: Trazabilidad de los requisitos de la Unidad 2.
| Requisito | Caso de uso | Clientes |
|---|---|---|
| RF-11 | CU-11 | Web y móvil |
| RF-12 | CU-12 | Web y móvil |
| RF-13 | CU-13 | Web y móvil |
| RF-14 | CU-14 | Web y móvil |
| RF-15 | CU-15 | Web y móvil |
| RF-16 | CU-16 | Web |
| RF-17 | CU-17 | Web |
