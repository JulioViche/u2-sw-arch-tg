<!-- Fuente del anexo Unidad 2 del ERS (TG.2.3). Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->

<!-- destino: anexo -->

# Anexo Unidad 2: Módulos Mashup y base de datos en la nube

Este anexo amplía la especificación de EurekaBank RESTful en Java con los requisitos de la Unidad 2: servicios Mashup (conversión monetaria, pagos con código QR, agencias y rutas, perfil y administración) y la base de datos alojada en la nube. Los casos de uso se detallan en el documento ECUD (ECUD6 a ECUD12).

## Casos de uso incorporados

![Diagrama de casos de uso de los módulos Mashup.](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Mashup.png){ancho=6.0}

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
| RNF-U2-01 | Base de datos en la nube | MySQL en AWS (Amazon RDS for MySQL), accesible desde el equipo de desarrollo solo mediante túnel de Session Manager. |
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
| ZXing (com.google.zxing) y qrcode.js | Generación y lectura de códigos QR. |

## Extensión del modelo de datos

Las migraciones Mashup agregan Agencia, Establecimiento, CodigoQR y PagoQR, y el rol de Credenciales (vch_rol).

![Modelo físico de las tablas Mashup.](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL_08_Mashup.png){ancho=6.0}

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

## Referencias

[1] J. Yu, B. Benatallah, F. Casati y F. Daniel, "Understanding mashup development," IEEE Internet Computing, vol. 12, n.º 5, pp. 44–52, 2008, doi: 10.1109/MIC.2008.114.

[2] M. P. Papazoglou, P. Traverso, S. Dustdar y F. Leymann, "Service-oriented computing: State of the art and research challenges," Computer, vol. 40, n.º 11, pp. 38–45, 2007, doi: 10.1109/MC.2007.400.

[3] C. Pautasso, O. Zimmermann y F. Leymann, "RESTful web services vs. 'big' web services: Making the right architectural decision," en Proc. 17th Int. Conf. World Wide Web (WWW '08), 2008, pp. 805–814, doi: 10.1145/1367497.1367606.

[4] P. Mell y T. Grance, "The NIST definition of cloud computing," NIST, Gaithersburg, MD, EE. UU., SP 800-145, 2011, doi: 10.6028/NIST.SP.800-145.

[5] D. Luxen y C. Vetter, "Real-time routing with OpenStreetMap data," en Proc. 19th ACM SIGSPATIAL Int. Conf. Advances in Geographic Information Systems, 2011, pp. 513–516, doi: 10.1145/2093973.2094062.

[6] R. T. Fielding, "Architectural styles and the design of network-based software architectures," tesis doctoral, University of California, Irvine, 2000.

[7] T. Bray, Ed., "The JavaScript Object Notation (JSON) data interchange format," IETF, RFC 8259, 2017, doi: 10.17487/RFC8259.

[8] R. Fielding, M. Nottingham y J. Reschke, Eds., "HTTP semantics," IETF, RFC 9110, 2022, doi: 10.17487/RFC9110.

[9] K. Moriarty, B. Kaliski y A. Rusch, "PKCS #5: Password-based cryptography specification version 2.1," IETF, RFC 8018, 2017, doi: 10.17487/RFC8018.

[10] ISO/IEC/IEEE 29148:2018, Systems and software engineering — Life cycle processes — Requirements engineering, ISO, Ginebra, 2018.

[11] ISO/IEC 18004:2015, Information technology — Automatic identification and data capture techniques — QR Code bar code symbology specification, ISO, Ginebra, 2015.

[12] Object Management Group, "OMG Unified Modeling Language (OMG UML), Version 2.5.1," formal/17-12-05, 2017. [En línea]. Disponible: https://www.omg.org/spec/UML/2.5.1

[13] Amazon Web Services, "Amazon EC2 User Guide." [En línea]. Disponible: https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/

[14] Amazon Web Services, "AWS Systems Manager Session Manager," AWS Systems Manager User Guide. [En línea]. Disponible: https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html

[15] Amazon Web Services, "What is AWS Secrets Manager?" [En línea]. Disponible: https://docs.aws.amazon.com/secretsmanager/latest/userguide/intro.html

[16] Eclipse Foundation, "Jakarta EE Platform 11." [En línea]. Disponible: https://jakarta.ee/specifications/platform/11/

[17] Eclipse Foundation, "Jakarta RESTful Web Services 4.0." [En línea]. Disponible: https://jakarta.ee/specifications/restful-ws/4.0/

[18] Payara Services, "Payara Server Community Documentation." [En línea]. Disponible: https://docs.payara.fish/community/

[19] Oracle, "MySQL 8.4 Reference Manual." [En línea]. Disponible: https://dev.mysql.com/doc/refman/8.4/en/

[20] Google, "Android Developers: Guía para desarrolladores." [En línea]. Disponible: https://developer.android.com/guide

[21] ZXing Project, "ZXing ('Zebra Crossing') barcode scanning library." [En línea]. Disponible: https://github.com/zxing/zxing

[22] Frankfurter, "Frankfurter API documentation." [En línea]. Disponible: https://frankfurter.dev/

[23] European Central Bank, "Euro foreign exchange reference rates." [En línea]. Disponible: https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html

[24] Leaflet, "Leaflet API reference, v1.9.4." [En línea]. Disponible: https://leafletjs.com/reference.html

[25] OpenStreetMap Foundation, "Copyright and License." [En línea]. Disponible: https://www.openstreetmap.org/copyright
