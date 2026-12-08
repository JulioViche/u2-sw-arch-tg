USE [dotnet_restful_nube];
GO
-- TG2.4 Mashup: usuario administrador para emitir códigos QR de comercios (RF11-RF12). Idempotente.
-- El inicio de sesión exige un cliente asociado: ADMIN se vincula al cliente 00001.
-- Usuario de prueba ADMIN / Admin123! (hash PBKDF2-SHA256, 600000 iteraciones, mismo formato que Pbkdf2SecretHasher).
IF NOT EXISTS (SELECT 1 FROM dbo.Credenciales WHERE usuario = 'ADMIN')
    INSERT dbo.Credenciales (usuario, contrasena, chr_cliecodigo, rol_movil)
    VALUES ('ADMIN', 'pbkdf2-sha256$600000$t-LW501YRtOIyLDpTZlqTw$Vne7fAmJ1rv1EErewUvznb5VFf96fpZl1cnS7wmBhH8', '00001', 'ADMIN');
GO
UPDATE dbo.Credenciales SET chr_cliecodigo = '00001' WHERE usuario = 'ADMIN' AND chr_cliecodigo IS NULL;
GO
