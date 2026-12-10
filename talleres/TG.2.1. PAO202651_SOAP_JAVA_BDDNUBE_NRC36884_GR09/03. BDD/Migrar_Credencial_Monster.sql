USE eurekabank_gr09;

UPDATE Credenciales
SET contrasena = 'pbkdf2-sha256$600000$EjRWeJq83vARIjNEVWZ3iA$aHpJvNp-1xYyxGCK0izXkt8PmAzZ2cVZGg3ttdif1Wo'
WHERE LOWER(usuario) = 'monster';
