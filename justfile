# Comandos cortos para EurekaBank U2 (requiere just: https://just.systems). Lista: just --list
set windows-shell := ["pwsh", "-NoLogo", "-NoProfile", "-Command"]

infra := "workspace/scripts/infra"

# Inicia el servidor Unterm sin ventana si aun no esta disponible
unterm:
    & ./{{infra}}/iniciar-unterm.ps1

# Levanta los que no estén arriba, en NetBeans/Visual Studio: just up | just up 21 24 | just up java
up *servidores:
    & ./{{infra}}/levantar-servidores.ps1 {{servidores}}

# Reinicia aunque ya estén levantados: just restart | just restart 23
restart *servidores:
    & ./{{infra}}/levantar-servidores.ps1 -Reiniciar {{servidores}}

# Igual que up, pero sin abrir los IDE (.NET en segundo plano)
up-bg *servidores:
    & ./{{infra}}/levantar-servidores.ps1 -SinIde {{servidores}}

# Detiene servidores: just down | just down 22
down *servidores:
    & ./{{infra}}/levantar-servidores.ps1 -Detener {{servidores}}

# Muestra EC2, túneles y servidores sin cambiar nada
estado:
    & ./{{infra}}/levantar-servidores.ps1 -Estado

# Regenera las APK móviles en talleres/<taller>/04. CLIMOV/APK: just apks | just apks 21 24 | just apks dotnet
apks *talleres:
    & ./{{infra}}/compilar-apks.ps1 {{talleres}}

# Enciende la EC2 y abre los túneles a la base
db:
    & ./{{infra}}/bddnube.ps1

# Cierra los túneles (la EC2 sigue encendida)
db-off:
    & ./{{infra}}/bddnube.ps1 -Detener

# Cierra los túneles y apaga la EC2 (deja de cobrar cómputo)
ec2-off:
    & ./{{infra}}/bddnube.ps1 -ApagarEc2
