/*
Empresa        :  EurekaBank
Software       :  Sistema de Cuentas de Ahorro
DBMS           :  MySQL Server
Base de Datos  :  eurekabank_gr09
Script         :  Carga Datos
Responsable    :  Ing. Eric Gustavo Coronel Castillo
Email          :  gcoronelc@gmail.com
Sitio Web      :  www.desarrollasoftware.com
Blog           :  http://gcoronelc.blogspot.com
*/

-- =============================================
-- Seleccionar la base de datos
-- =============================================

USE eurekabank_gr09;
set names utf8;


-- =============================================
-- Cargar Datos de Prueba
-- =============================================

-- Tabla: Moneda

INSERT INTO Moneda values ( '01', 'Soles' );
INSERT INTO Moneda values ( '02', 'Dolares' );
INSERT INTO Moneda values ( '03', 'Euros' );

-- Tabla: CargoMantenimiento

INSERT INTO CargoMantenimiento values ( '01', 3500.00, 7.00 );
INSERT INTO CargoMantenimiento values ( '02', 1200.00, 2.50 );
INSERT INTO CargoMantenimiento values ( '03', 1500.00, 3.00 );

-- Tabla: CargoMovimiento

INSERT INTO CostoMovimiento values ( '01', 2.00 );
INSERT INTO CostoMovimiento values ( '02', 0.60 );
INSERT INTO CostoMovimiento values ( '03', 0.50 );

-- Tabla: InteresMensual

INSERT INTO InteresMensual values ( '01', 0.70 );
INSERT INTO InteresMensual values ( '02', 0.60 );
INSERT INTO InteresMensual values ( '03', 0.50 );

-- Tabla: TipoMovimiento

INSERT INTO TipoMovimiento values( '001', 'Apertura de Cuenta', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '002', 'Cancelar Cuenta', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '003', 'Deposito', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '004', 'Retiro', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '005', 'Interes', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '006', 'Mantenimiento', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '007', 'ITF', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '008', 'Transferencia', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '009', 'Transferencia', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '010', 'Cargo por Movimiento', 'SALIDA', 'ACTIVO' );

-- Tabla: Sucursal

INSERT INTO Sucursal values( '001', 'Sipan', 'Chiclayo', 'Av. Balta 1456', 2 );
INSERT INTO Sucursal values( '002', 'Chan Chan', 'Trujillo', 'Jr. Independencia 456', 3 );
INSERT INTO Sucursal values( '003', 'Los Olivos', 'Lima', 'Av. Central 1234', 0 );
INSERT INTO Sucursal values( '004', 'Pardo', 'Lima', 'Av. Pardo 345 - Miraflores', 0 );
INSERT INTO Sucursal values( '005', 'Misti', 'Arequipa', 'Bolivar 546', 0 );
INSERT INTO Sucursal values( '006', 'Machupicchu', 'Cusco', 'Calle El Sol 534', 0 );
INSERT INTO Sucursal values( '007', 'Grau', 'Piura', 'Av. Grau 1528', 0 );


-- Tabla: Empleado

INSERT INTO Empleado VALUES( '9999', 'Internet', 'Internet', 'internet', 'Internet', 'internet' );
INSERT INTO Empleado VALUES( '0001', 'Romero', 'Castillo', 'Carlos Alberto', 'Trujillo', 'Call1 1 Nro. 456' );
INSERT INTO Empleado VALUES( '0002', 'Castro', 'Vargas', 'Lidia', 'Lima', 'Federico Villarreal 456 - SMP' );
INSERT INTO Empleado VALUES( '0003', 'Reyes', 'Ortiz', 'Claudia', 'Lima', 'Av. AviaciÃ³n 3456 - San Borja' );
INSERT INTO Empleado VALUES( '0004', 'Ramos', 'Garibay', 'Angelica', 'Chiclayo', 'Calle Barcelona 345' );
INSERT INTO Empleado VALUES( '0005', 'Ruiz', 'Zabaleta', 'Claudia', 'Cusco', 'Calle Cruz Verde 364' );
INSERT INTO Empleado VALUES( '0006', 'Cruz', 'Tarazona', 'Ricardo', 'Areguipa', 'Calle La Gruta 304' );
INSERT INTO Empleado VALUES( '0007', 'Diaz', 'Flores', 'Edith', 'Lima', 'Av. Pardo 546' );
INSERT INTO Empleado VALUES( '0008', 'Sarmiento', 'Bellido', 'Claudia Rocio', 'Areguipa', 'Calle Alfonso Ugarte 1567' );
INSERT INTO Empleado VALUES( '0009', 'Pachas', 'Sifuentes', 'Luis Alberto', 'Trujillo', 'Francisco Pizarro 1263' );
INSERT INTO Empleado VALUES( '0010', 'Tello', 'Alarcon', 'Hugo Valentin', 'Cusco', 'Los Angeles 865' );
INSERT INTO Empleado VALUES( '0011', 'Carrasco', 'Vargas', 'Pedro Hugo', 'Chiclayo', 'Av. Balta 1265' );
INSERT INTO Empleado VALUES( '0012', 'Mendoza', 'Jara', 'Monica Valeria', 'Lima', 'Calle Las Toronjas 450' );
INSERT INTO Empleado VALUES( '0013', 'Espinoza', 'Melgar', 'Victor Eduardo', 'Huancayo', 'Av. San Martin 6734 Dpto. 508 ' );
INSERT INTO Empleado VALUES( '0014', 'Hidalgo', 'Sandoval', 'Milagros Leonor', 'Chiclayo', 'Av. Luis Gonzales 1230' );


-- Tabla: Usuario

INSERT INTO Usuario VALUES( '9999',  'internet',     SHA('internet'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0001',  'cromero',      SHA('chicho'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0002',  'lcastro',      SHA('flaca'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0003',  'creyes',       SHA('linda'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0004',  'aramos',       SHA('china'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0005',  'cvalencia',    SHA('angel'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0006',  'rcruz',        SHA('cerebro'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0007',  'ediaz',        SHA('princesa'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0008',  'csarmiento',   SHA('chinita'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0009',  'lpachas',      SHA('gato'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0010',  'htello',       SHA('machupichu'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0011',  'pcarrasco',    SHA('tinajones'), 'ACTIVO' );

-- Tabla: Modulo

INSERT INTO Modulo VALUES( 1, 'Procesos', 'ACTIVO');
INSERT INTO Modulo VALUES( 2, 'Tablas', 'ACTIVO');
INSERT INTO Modulo VALUES( 3, 'Consultas', 'ACTIVO');
INSERT INTO Modulo VALUES( 4, 'Reportes', 'ACTIVO');
INSERT INTO Modulo VALUES( 5, 'Util', 'ACTIVO');
INSERT INTO Modulo VALUES( 6, 'Seguridad', 'ACTIVO');

-- Tabla: Permiso

-- Usuario: 0001
INSERT INTO Permiso VALUES( '0001', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 6, 'ACTIVO');

-- Usuario: 0002
INSERT INTO Permiso VALUES( '0002', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 5, 'CANCELADO');
INSERT INTO Permiso VALUES( '0002', 6, 'CANCELADO');

-- Usuario: 0003
INSERT INTO Permiso VALUES( '0003', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 2, 'CANCELADO');
INSERT INTO Permiso VALUES( '0003', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 6, 'CANCELADO');

-- Usuario: 0004
INSERT INTO Permiso VALUES( '0004', 1, 'CANCELADO');
INSERT INTO Permiso VALUES( '0004', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 4, 'CANCELADO');
INSERT INTO Permiso VALUES( '0004', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 6, 'CANCELADO');

-- Usuario: 0005
INSERT INTO Permiso VALUES( '0005', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 2, 'CANCELADO');
INSERT INTO Permiso VALUES( '0005', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 6, 'CANCELADO');

-- Usuario: 0006
INSERT INTO Permiso VALUES( '0006', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 6, 'ACTIVO');

-- Usuario: 0007
INSERT INTO Permiso VALUES( '0007', 1, 'CANCELADO');
INSERT INTO Permiso VALUES( '0007', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 4, 'CANCELADO');
INSERT INTO Permiso VALUES( '0007', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 6, 'CANCELADO');


-- Asignado

INSERT INTO Asignado values( '000001', '001', '0004', '20071115', null );
INSERT INTO Asignado values( '000002', '002', '0001', '20071120', null );
INSERT INTO Asignado values( '000003', '003', '0002', '20071128', null );
INSERT INTO Asignado values( '000004', '004', '0003', '20071212', '20080325' );
INSERT INTO Asignado values( '000005', '005', '0006', '20071220', null );
INSERT INTO Asignado values( '000006', '006', '0005', '20080105', null );
INSERT INTO Asignado values( '000007', '004', '0007', '20080107', null );
INSERT INTO Asignado values( '000008', '005', '0008', '20080107', null );
INSERT INTO Asignado values( '000009', '001', '0011', '20080108', null );
INSERT INTO Asignado values( '000010', '002', '0009', '20080108', null );
INSERT INTO Asignado values( '000011', '006', '0010', '20080108', null );

-- Tabla: Parametro

INSERT INTO Parametro values( '001', 'ITF - Impuesto a la Transacciones Financieras', '0.08', 'ACTIVO' );
INSERT INTO Parametro values( '002', 'NÃºmero de Operaciones Sin Costo', '15', 'ACTIVO' );

-- Tabla: Cliente

INSERT INTO Cliente values( '00001', 'CORONEL', 'CASTILLO', 'ERIC GUSTAVO', '06914897', 'LIMA', 'LOS OLIVOS', '996-664-457', 'gcoronelc@gmail.com' );
INSERT INTO Cliente values( '00002', 'VALENCIA', 'MORALES', 'PEDRO HUGO', '01576173', 'LIMA', 'MAGDALENA', '924-7834', 'pvalencia@terra.com.pe' );
INSERT INTO Cliente values( '00003', 'MARCELO', 'VILLALOBOS', 'RICARDO', '10762367', 'LIMA', 'LINCE', '993-62966', 'ricardomarcelo@hotmail.com' );
INSERT INTO Cliente values( '00004', 'ROMERO', 'CASTILLO', 'CARLOS ALBERTO', '06531983', 'LIMA', 'LOS OLIVOS', '865-84762', 'c.romero@hotmail.com' );
INSERT INTO Cliente values( '00005', 'ARANDA', 'LUNA', 'ALAN ALBERTO', '10875611', 'LIMA', 'SAN ISIDRO', '834-67125', 'a.aranda@hotmail.com' );
INSERT INTO Cliente values( '00006', 'AYALA', 'PAZ', 'JORGE LUIS', '10679245', 'LIMA', 'SAN BORJA', '963-34769', 'j.ayala@yahoo.com' );
INSERT INTO Cliente values( '00007', 'CHAVEZ', 'CANALES', 'EDGAR RAFAEL', '10145693', 'LIMA', 'MIRAFLORES', '999-96673', 'e.chavez@gmail.com' );
INSERT INTO Cliente values( '00008', 'FLORES', 'CHAFLOQUE', 'ROSA LIZET', '10773456', 'LIMA', 'LA MOLINA', '966-87567', 'r.florez@hotmail.com' );
INSERT INTO Cliente values( '00009', 'FLORES', 'CASTILLO', 'CRISTIAN RAFAEL', '10346723', 'LIMA', 'LOS OLIVOS', '978-43768', 'c.flores@hotmail.com' );
INSERT INTO Cliente values( '00010', 'GONZALES', 'GARCIA', 'GABRIEL ALEJANDRO', '10192376', 'LIMA', 'SAN MIGUEL', '945-56782', 'g.gonzales@yahoo.es' );
INSERT INTO Cliente values( '00011', 'LAY', 'VALLEJOS', 'JUAN CARLOS', '10942287', 'LIMA', 'LINCE', '956-12657', 'j.lay@peru.com' );
INSERT INTO Cliente values( '00012', 'MONTALVO', 'SOTO', 'DEYSI LIDIA', '10612376', 'LIMA', 'SURCO', '965-67235', 'd.montalvo@hotmail.com' );
INSERT INTO Cliente values( '00013', 'RICALDE', 'RAMIREZ', 'ROSARIO ESMERALDA', '10761324', 'LIMA', 'MIRAFLORES', '991-23546', 'r.ricalde@gmail.com' );
INSERT INTO Cliente values( '00014', 'RODRIGUEZ', 'FLORES', 'ENRIQUE MANUEL', '10773345', 'LIMA', 'LINCE', '976-82838', 'e.rodriguez@gmail.com' );
INSERT INTO Cliente values( '00015', 'ROJAS', 'OSCANOA', 'FELIX NINO', '10238943', 'LIMA', 'LIMA', '962-32158', 'f.rojas@yahoo.com' );
INSERT INTO Cliente values( '00016', 'TEJADA', 'DEL AGUILA', 'TANIA LORENA', '10446791', 'LIMA', 'PUEBLO LIBRE', '966-23854', 't.tejada@hotmail.com' );
INSERT INTO Cliente values( '00017', 'VALDEVIESO', 'LEYVA', 'LIDIA ROXANA', '10452682', 'LIMA', 'SURCO', '956-78951', 'r.valdivieso@terra.com.pe' );
INSERT INTO Cliente values( '00018', 'VALENTIN', 'COTRINA', 'JUAN DIEGO', '10398247', 'LIMA', 'LA MOLINA', '921-12456', 'j.valentin@terra.com.pe' );
INSERT INTO Cliente values( '00019', 'YAURICASA', 'BAUTISTA', 'YESABETH', '10934584', 'LIMA', 'MAGDALENA', '977-75777', 'y.yauricasa@terra.com.pe' );
INSERT INTO Cliente values( '00020', 'ZEGARRA', 'GARCIA', 'FERNANDO MOISES', '10772365', 'LIMA', 'SAN ISIDRO', '936-45876', 'f.zegarra@hotmail.com' );

-- Tabla: Cuenta

INSERT INTO Cuenta values('00200001','01','002','0001','00008',7000,'20080105','ACTIVO',15,'123456');
INSERT INTO Cuenta values('00200002','01','002','0001','00001',6800,'20080109','ACTIVO',3,'123456');
INSERT INTO Cuenta values('00200003','02','002','0001','00007',6000,'20080111','ACTIVO',6,'123456');
INSERT INTO Cuenta values('00100001','01','001','0004','00005',6900,'20080106','ACTIVO',7,'123456');
INSERT INTO Cuenta values('00100002','02','001','0004','00005',4500,'20080108','ACTIVO',4,'123456');
INSERT INTO Cuenta values('00100003','01','001','0004','00005',4000,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100004','02','001','0004','00005',3000,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100005','03','001','0004','00005',2500,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100006','03','001','0004','00005',1800,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00300001','01','003','0002','00010',0000,'20080107','CANCELADO',3,'123456');


-- Tabla: Movimiento

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',01,'20080108','0004','001',1800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',02,'20080125','0004','004',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',03,'20080213','0004','003',2200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',04,'20080308','0004','003',1500,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',01,'20080106','0004','001',2800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',02,'20080115','0004','003',3200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',03,'20080120','0004','004',0800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',04,'20080214','0004','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',05,'20080225','0004','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',06,'20080303','0004','004',0800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',07,'20080315','0004','003',1000,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',01,'20080111','0001','001',2500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',02,'20080117','0001','003',1500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',03,'20080120','0001','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',04,'20080209','0001','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',05,'20080225','0001','003',3500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',06,'20080311','0001','004',0500,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',01,'20080109','0001','001',3800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',02,'20080120','0001','003',4200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',03,'20080306','0001','004',1200,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',01,'20080105','0001','001',5000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',02,'20080107','0001','003',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',03,'20080109','0001','004',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',04,'20080111','0001','003',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',05,'20080113','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',06,'20080115','0001','004',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',07,'20080119','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',08,'20080121','0001','004',3000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',09,'20080123','0001','003',7000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',10,'20080127','0001','004',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',11,'20080130','0001','004',3000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',12,'20080204','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',13,'20080208','0001','004',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',14,'20080213','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',15,'20080219','0001','004',1000,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',01,'20080107','0002','001',5600,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',02,'20080118','0002','003',1400,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',03,'20080125','0002','002',7000,null);


--  Tabla: Contador

INSERT INTO Contador Values( 'Moneda', 2, 2 );
INSERT INTO Contador Values( 'TipoMovimiento', 10, 3 );
INSERT INTO Contador Values( 'Sucursal', 7, 3 );
INSERT INTO Contador Values( 'Empleado', 14, 4 );
INSERT INTO Contador Values( 'Asignado', 11, 6 );
INSERT INTO Contador Values( 'Parametro', 2, 3 );
INSERT INTO Contador Values( 'Cliente', 20, 5 );

-- Tabla Credenciales

INSERT INTO Credenciales (usuario, contrasena, chr_cliecodigo)
VALUES ('MONSTER', 'pbkdf2-sha256$600000$EjRWeJq83vARIjNEVWZ3iA$aHpJvNp-1xYyxGCK0izXkt8PmAzZ2cVZGg3ttdif1Wo', '00005');

-- Rol de administración (Mashup: emisión de códigos QR)
UPDATE Credenciales SET vch_rol = 'ADMIN' WHERE usuario = 'MONSTER';



