$env:JAVA_HOME = "C:\Users\TheJVC\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& "C:\Users\TheJVC\Payara_Server\bin\asadmin.bat" start-domain --verbose domain1

