-- Usuarios de prueba del mashup (mismos que la referencia): jperez, mlopez, candrade, atorres y admin (contraseñas fuera del repositorio)
-- Idempotente: se puede ejecutar varias veces.
USE eurekabank_gr09;

INSERT INTO Credenciales (usuario, contrasena, chr_cliecodigo, vch_rol) VALUES
    ('jperez', 'pbkdf2-sha256$600000$Xn3fAgjd9e-6Zske6TqHYQ$2orjhO_43JPbq2qFdo6Qw66OyPOdSkxeH-0-WrgbJhQ', '00001', 'CLIENTE'),
    ('mlopez', 'pbkdf2-sha256$600000$K4pg6MkWaaouX7ItjJh6qg$jKAFMRH-vjff6Eb55T2YfQoxA3dDYSlFSRjx8X5BRAE', '00007', 'CLIENTE'),
    ('candrade', 'pbkdf2-sha256$600000$9vyhp9gRSXrg4V90BFEUCw$6PXSb55TUZB8u4SxMFBy_OD-NCJrLowQ37pRcANi2ic', '00008', 'CLIENTE'),
    ('atorres', 'pbkdf2-sha256$600000$5ZfiJA6RBmBUgdjxF3OX4g$2HqPWVvCssUQ-t9zyFnqhlLVlWlGcWRH67pIG0kZRa8', '00010', 'CLIENTE'),
    ('admin', 'pbkdf2-sha256$600000$Ol8fyBzCpmQIaEDH2LjLBQ$pbFBgAF_bLwn8tIDIuLYEPweB6hJ9MLgjHyZ0_r3hCg', '00005', 'ADMIN')
ON DUPLICATE KEY UPDATE contrasena = VALUES(contrasena), chr_cliecodigo = VALUES(chr_cliecodigo), vch_rol = VALUES(vch_rol);
