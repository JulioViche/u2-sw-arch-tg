$env:JAVA_HOME = "C:\Users\TheJVC\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

Write-Host "Packaging TG.1.1 (SOAP Java SERVIDOR)..."
& mvn -f "TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. SERVIDOR\pom.xml" clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Fallo empaquetado TG.1.1 SERVIDOR" }

Write-Host "`nPackaging TG.1.1 (SOAP Java CLIWEB)..."
& mvn -f "TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. CLIWEB\pom.xml" clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Fallo empaquetado TG.1.1 CLIWEB" }

Write-Host "`nPackaging TG.1.3 (RESTful Java SERVIDOR)..."
& mvn -f "TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. SERVIDOR\pom.xml" clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Fallo empaquetado TG.1.3 SERVIDOR" }

Write-Host "`nPackaging TG.1.3 (RESTful Java CLIWEB)..."
& mvn -f "TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. CLIWEB\pom.xml" clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Fallo empaquetado TG.1.3 CLIWEB" }

Write-Host "`n[SUCCESS] Todos los WARs (Servidores y Clientes Web) empaquetados exitosamente!" -ForegroundColor Green
