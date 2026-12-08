-- Usuario de prueba MONSTER / MONSTER9 (hash PBKDF2-SHA256, 210000 iteraciones).
USE [conuni_soap_dotnet];
GO
IF NOT EXISTS (SELECT 1 FROM dbo.usuarios WHERE username = 'MONSTER')
    INSERT INTO dbo.usuarios (username, password_hash) VALUES ('MONSTER', 'pbkdf2-sha256$210000$K04jJ1IDEYwxQ034c199Ow==$chYr/evjHgHIwuHyfbz+2EbUk5ESnLHQaN+Tz/gzfy0=');
GO
