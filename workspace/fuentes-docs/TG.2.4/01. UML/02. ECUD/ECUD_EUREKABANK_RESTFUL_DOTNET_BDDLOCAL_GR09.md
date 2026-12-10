# Especificación de casos de uso de EurekaBank RESTful .NET

TG.2.4 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## Actores y reglas comunes

Actor principal: cliente bancario. Las operaciones tras el inicio de sesión requieren un token activo y una cuenta asignada cuando corresponda. Un resultado aceptado presenta al usuario la información devuelta por el servidor. Un error no debe mostrarse como confirmación.

## CU-01 Autenticar

- **Requisito y servicio.** RF-01, `POST /login`.
- **Precondición.** El cliente puede contactar la API.
- **Flujo principal.** El usuario ingresa sus credenciales. Con una sesión válida, el cliente presenta las cuentas asignadas.
- **Flujo alternativo.** Si las credenciales no son válidas o no se establece conexión, el cliente informa el fallo y conserva el acceso al inicio de sesión.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-02 Consultar cuentas

- **Requisito y servicio.** RF-02, `GET /cuentas`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El cliente recupera las cuentas asignadas a la sesión y presenta número, moneda y saldo.
- **Flujo alternativo.** La sesión vencida exige autenticarse. Si no hay cuentas asignadas, no se habilitan operaciones sobre una cuenta.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-03 Consultar movimientos

- **Requisito y servicio.** RF-03, `GET /movimientos`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El usuario selecciona una cuenta. El cliente solicita sus movimientos y presenta el resultado para esa cuenta.
- **Flujo alternativo.** Con una cuenta fuera del alcance de la sesión se rechaza la consulta. Si no hay movimientos, se presenta el estado vacío.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-04 Registrar depósito

- **Requisito y servicio.** RF-04, `POST /depositos`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El usuario indica un importe positivo para la cuenta seleccionada. El servidor registra el depósito y el cliente muestra el resultado.
- **Flujo alternativo.** Si el importe es inválido o la cuenta no está habilitada para la sesión, se rechaza la solicitud.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-05 Registrar retiro

- **Requisito y servicio.** RF-05, `POST /retiros`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El usuario confirma la cuenta y un importe positivo. Si hay saldo suficiente, el servidor registra el retiro.
- **Flujo alternativo.** Si falta saldo o la solicitud es inválida, se informa el rechazo y no debe registrarse un retiro.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-06 Transferir

- **Requisito y servicio.** RF-06, `POST /transferencias`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El usuario elige origen y destino distintos de la misma moneda, indica un importe positivo y confirma. El servidor aplica el débito y el crédito.
- **Flujo alternativo.** Con fondos insuficientes, divisas incompatibles o cuentas inválidas, se rechaza la transferencia. Los dos movimientos se tratan como una sola operación.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## CU-07 Cerrar sesión

- **Requisito y servicio.** RF-07, `POST /logout`.
- **Precondición.** El usuario tiene una sesión activa.
- **Flujo principal.** El usuario cierra la sesión. El cliente limpia el estado de autenticación y vuelve al acceso.
- **Flujo alternativo.** Si la sesión ya venció, el usuario vuelve al acceso para autenticarse de nuevo.
- **Poscondición.** El cliente refleja el resultado de la operación y conserva un estado coherente con la sesión.

## Recorrido de interfaz y verificación

En Android, «Mis Cuentas» lleva a «Operaciones». Movimientos, depósito, retiro y transferencia se abren en paneles separados, con regreso al menú de la cuenta activa.

Compilación sin errores ni advertencias de la API EurekaBank, el cliente web y el APK MAUI. La API pasó las pruebas locales de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión. Se comprobaron los saldos de origen y destino. AWS sigue pendiente. El perfil `eureka` devolvió sesión vencida y el túnel previsto para SQL Server en `127.0.0.1:11433` estaba cerrado.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Pantalla Mis Cuentas con datos de prueba](../../../../capturas/TG.2.4-verificacion-local/MovilCuentas.png)

![Menú de la cuenta activa en Android](../../../../capturas/TG.2.4-verificacion-local/MovilOperaciones.png)

![Historial de movimientos de la cuenta de prueba](../../../../capturas/TG.2.4-verificacion-local/MovilMovimientos.png)

![Panel para registrar un depósito](../../../../capturas/TG.2.4-verificacion-local/MovilDeposito.png)

![Panel para registrar un retiro](../../../../capturas/TG.2.4-verificacion-local/MovilRetiro.png)

![Panel para transferir a una cuenta de moneda compatible](../../../../capturas/TG.2.4-verificacion-local/MovilTransferencia.png)
