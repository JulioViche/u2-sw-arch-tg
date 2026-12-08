-- Usuario de prueba MONSTER / MONSTER9 (hash PBKDF2-SHA256, 210000 iteraciones).
USE conuni_soap_java;
INSERT INTO usuarios (username, password_hash)
SELECT 'MONSTER', 'pbkdf2-sha256$210000$K04jJ1IDEYwxQ034c199Ow==$chYr/evjHgHIwuHyfbz+2EbUk5ESnLHQaN+Tz/gzfy0='
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'MONSTER');
