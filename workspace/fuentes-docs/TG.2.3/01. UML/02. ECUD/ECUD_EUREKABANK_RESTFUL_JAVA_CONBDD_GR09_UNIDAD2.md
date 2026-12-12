<!-- Fuente de ECUD6 a ECUD12 (TG.2.3). Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->

<!-- destino: casos -->

# ECUD6 — CONVERTIR MONEDA

A continuación, se presenta ECUD6 (CU-11) para EurekaBank mediante RESTful en Java. Actor principal: Usuario bancario.

Tabla: ECUD Convertir moneda.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Convertir moneda |
| Identificador | ECUD6 |
| Descripción | Permite consultar la equivalencia de un monto entre dos monedas con la tasa de referencia publicada por Frankfurter API. No mueve dinero ni registra movimientos. |
| Meta | Mostrar el monto convertido, la tasa aplicada y su fecha de referencia. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión activa del usuario bancario y el servidor tiene salida a Internet hacia api.frankfurter.dev. |
| Post condiciones | El cliente presenta el resultado de la conversión. La base de datos no cambia. |

![Caso de uso Convertir moneda](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Conversion.png)

![Actividad Convertir moneda](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_Conversion.png)

![Secuencia Convertir moneda](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_Conversion.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre Conversión e ingresa moneda de origen, moneda de destino y monto. | 2. Valida que las monedas estén indicadas y que el monto sea positivo. |
| 3. Solicita la conversión. | 4. Envía origen, destino y monto al API REST. |
| 5. Espera el resultado. | 6. El servidor consulta GET https://api.frankfurter.dev/v2/rate/{origen}/{destino} y calcula el monto convertido. |
| 7. Revisa el resultado. | 8. Presenta el monto convertido, la tasa y la fecha de referencia. |

Flujo alternativo:
- A1. Monto vacío, no numérico o no positivo: el cliente muestra el error y no envía la solicitud.
- A2. Moneda no soportada o Frankfurter API no disponible: el servicio devuelve un error y el cliente lo muestra sin un resultado parcial.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno.

# ECUD7 — PAGAR CON CÓDIGO QR

A continuación, se presenta ECUD7 (CU-12) para EurekaBank mediante RESTful en Java. Actor principal: Usuario bancario.

Tabla: ECUD Pagar con código QR.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Pagar con código QR |
| Identificador | ECUD7 |
| Descripción | Permite pagar a un comercio afiliado a partir de su código QR. El importe se debita de una cuenta del titular y se acredita en la cuenta receptora del comercio. |
| Meta | Registrar el pago una sola vez y entregar su comprobante. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión activa. La cuenta de origen pertenece al titular, está activa y tiene saldo. El comercio y su código QR están activos. |
| Post condiciones | Con éxito, en una transacción se debita la cuenta de origen, se acredita la cuenta del comercio y se registra el pago en PagoQR con una referencia única. Ante un error no cambia ningún saldo. |

![Caso de uso Pagar con código QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_PagoQr.png)

![Actividad Pagar con código QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_PagoQr.png)

![Secuencia Pagar con código QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_PagoQr.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre Pagos QR y escanea, elige una imagen o selecciona el comercio afiliado. | 2. Obtiene el token del código QR y muestra los datos del comercio. |
| 3. Selecciona la cuenta de origen e ingresa el importe. | 4. Valida que la cuenta esté elegida y que el importe sea positivo. |
| 5. Confirma el pago. | 6. Envía al API REST el token de sesión, la cuenta, el token QR, el importe y una clave de idempotencia. |
| 7. Espera la validación. | 8. El servicio comprueba el código QR, la titularidad, el estado, la moneda y el saldo. |
| 9. Recibe el comprobante. | 10. En una transacción debita el origen, acredita al comercio y registra el pago con su referencia. |

Flujo alternativo:
- A1. Código QR inexistente, inactivo o expirado: el servicio rechaza el pago sin movimientos.
- A2. Saldo insuficiente o moneda distinta a la del comercio: el servicio rechaza el pago sin movimientos.
- A3. Reenvío con la misma clave de idempotencia: la restricción única de PagoQR impide registrar un segundo pago.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Consultar comprobante e historial QR (ECUD8).

# ECUD8 — CONSULTAR COMPROBANTE E HISTORIAL QR

A continuación, se presenta ECUD8 (CU-13) para EurekaBank mediante RESTful en Java. Actor principal: Usuario bancario.

Tabla: ECUD Consultar comprobante e historial QR.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Consultar comprobante e historial QR |
| Identificador | ECUD8 |
| Descripción | Permite revisar los pagos QR del titular y abrir el comprobante de uno de ellos. |
| Meta | Mostrar referencia, fecha, comercio, RUC, cuenta de origen, importe y estado del pago. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión activa. Para el comprobante, la referencia pertenece a un pago del titular. |
| Post condiciones | El cliente presenta el historial o el comprobante. La base de datos no cambia. |

![Caso de uso Consultar comprobante e historial QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Comprobante.png)

![Actividad Consultar comprobante e historial QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_Comprobante.png)

![Secuencia Consultar comprobante e historial QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_Comprobante.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre el historial de pagos QR. | 2. Solicita al API REST los pagos del titular con el token de sesión. |
| 3. Revisa la lista. | 4. Presenta los pagos con referencia, comercio, importe y estado. |
| 5. Selecciona una referencia. | 6. Solicita el comprobante de esa referencia. |
| 7. Revisa el comprobante. | 8. Presenta comercio, RUC, cuenta de origen, importe, fecha y estado. |

Flujo alternativo:
- A1. El titular no tiene pagos: el cliente muestra la lista vacía.
- A2. Referencia inexistente o de otro titular: el servicio rechaza la consulta.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno. Este caso extiende a Pagar con código QR (ECUD7).

# ECUD9 — LOCALIZAR AGENCIAS Y CALCULAR RUTA

A continuación, se presenta ECUD9 (CU-14) para EurekaBank mediante RESTful en Java. Actor principal: Usuario bancario.

Tabla: ECUD Localizar agencias y calcular ruta.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Localizar agencias y calcular ruta |
| Identificador | ECUD9 |
| Descripción | Muestra las agencias activas sobre un mapa de OpenStreetMap y calcula tiempos y rutas desde la ubicación del usuario con OSRM. |
| Meta | Recomendar la agencia más cercana por tiempo de viaje y mostrar la ruta. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión activa, hay acceso a Internet para las teselas y OSRM, y el usuario concede la ubicación o ingresa coordenadas. |
| Post condiciones | El cliente presenta el mapa, las agencias y la ruta. La base de datos no cambia. |

![Caso de uso Localizar agencias y calcular ruta](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Agencias.png)

![Actividad Localizar agencias y calcular ruta](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_Agencias.png)

![Secuencia Localizar agencias y calcular ruta](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_Agencias.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre Agencias. | 2. Solicita al API REST las agencias activas con sus coordenadas. |
| 3. Permite la ubicación o la ingresa manualmente. | 4. Dibuja la ubicación y las agencias en el mapa (Leaflet). |
| 5. Solicita la ruta. | 6. Consulta OSRM Table para los tiempos y OSRM Route para la geometría de la ruta. |
| 7. Revisa el resultado. | 8. Presenta la agencia recomendada, la distancia, la duración y la ruta. |

Flujo alternativo:
- A1. Ubicación denegada: se usan coordenadas manuales o solo la lista de agencias.
- A2. OSRM no responde: se muestran las agencias sin ruta calculada.
- A3. En los clientes móviles sin mapa embebido, la agencia seleccionada abre la ruta en el mapa externo.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno.

# ECUD10 — CONSULTAR PERFIL

A continuación, se presenta ECUD10 (CU-15) para EurekaBank mediante RESTful en Java. Actor principal: Usuario bancario.

Tabla: ECUD Consultar perfil.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Consultar perfil |
| Identificador | ECUD10 |
| Descripción | Muestra los datos personales del titular, su rol y el número de cuentas activas. |
| Meta | Permitir que el titular verifique los datos registrados por el banco. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión activa. |
| Post condiciones | El cliente presenta el perfil. La base de datos no cambia. |

![Caso de uso Consultar perfil](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Perfil.png)

![Actividad Consultar perfil](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_Perfil.png)

![Secuencia Consultar perfil](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_Perfil.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre Mi perfil. | 2. Solicita el perfil al API REST con el token de sesión. |
| 3. Espera la respuesta. | 4. El servicio lee el cliente, su rol (Credenciales.vch_rol) y sus cuentas activas. |
| 5. Revisa sus datos. | 6. Presenta identificación, nombre, contacto, dirección, rol y cuentas activas. |

Flujo alternativo:
- A1. Token caducado o revocado: el cliente solicita iniciar sesión nuevamente.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno.

# ECUD11 — ADMINISTRAR COMERCIOS Y CÓDIGOS QR

A continuación, se presenta ECUD11 (CU-16) para EurekaBank mediante RESTful en Java. Actor principal: Administrador.

Tabla: ECUD Administrar comercios y códigos QR.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Administrar comercios y códigos QR |
| Identificador | ECUD11 |
| Descripción | Permite al administrador registrar comercios afiliados con su cuenta receptora y emitir códigos QR para ellos. |
| Meta | Mantener comercios y códigos QR válidos para los pagos. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión con rol ADMIN. La cuenta receptora existe y no está asociada a otro comercio. |
| Post condiciones | Se registra el comercio en Establecimiento o el código en CodigoQR con un token único. |

![Caso de uso Administrar comercios y códigos QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_AdminQr.png)

![Actividad Administrar comercios y códigos QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_AdminQr.png)

![Secuencia Administrar comercios y códigos QR](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_AdminQr.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre la administración de comercios. | 2. Verifica el rol ADMIN y lista comercios y códigos emitidos. |
| 3. Ingresa nombre, RUC, dirección, contacto y cuenta receptora. | 4. Valida los campos obligatorios y la unicidad de RUC y cuenta. |
| 5. Confirma el registro. | 6. Guarda el comercio y actualiza la lista. |
| 7. Elige Emitir código QR para un comercio. | 8. Genera un token único, registra el código QR y muestra su imagen. |

Flujo alternativo:
- A1. Usuario sin rol ADMIN: el servicio deniega la operación.
- A2. RUC o cuenta receptora ya registrados: el servicio rechaza el comercio.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno.

# ECUD12 — ADMINISTRAR CLIENTES

A continuación, se presenta ECUD12 (CU-17) para EurekaBank mediante RESTful en Java. Actor principal: Administrador.

Tabla: ECUD Administrar clientes.
| Campo | Valor |
|---|---|
| Nombre Caso de Uso | Administrar clientes |
| Identificador | ECUD12 |
| Descripción | Permite al administrador consultar clientes y registrar uno nuevo con su primera cuenta y su credencial de acceso. |
| Meta | Dar de alta clientes con datos completos y una credencial protegida. |
| Estado | Aprobado |
| Versión | 1.0 |
| Autores | Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina |
| Fecha creación | 10/12/2026 |
| Fecha modificación | 10/12/2026 |
| Precondiciones | Existe una sesión con rol ADMIN. |
| Post condiciones | Se registran el cliente, su primera cuenta y su credencial con la contraseña derivada mediante PBKDF2. |

![Caso de uso Administrar clientes](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Clientes.png)

![Actividad Administrar clientes](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/02_ACTIVIDAD/GR09_Actividad_DA_Clientes.png)

![Secuencia Administrar clientes](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_Clientes.png)

Tabla: Flujo básico
| Actor | Sistema |
|---|---|
| 1. Abre la gestión de clientes. | 2. Verifica el rol ADMIN y lista los clientes. |
| 3. Busca un cliente o ingresa los datos de uno nuevo. | 4. Valida los campos y la unicidad de DNI y usuario. |
| 5. Confirma el registro. | 6. Registra el cliente, su primera cuenta y la credencial con hash PBKDF2. |
| 7. Revisa el resultado. | 8. Muestra el cliente registrado y su detalle. |

Flujo alternativo:
- A1. DNI o usuario ya existentes: el servicio rechaza el registro.
- A2. Usuario sin rol ADMIN: el servicio deniega la operación.

Casos de uso incluidos: Iniciar sesión (ECUD1).

Casos de uso extendidos: Ninguno.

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
