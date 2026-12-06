@echo off
REM Inicia El Limoncito con el perfil de producción (Sprint 5).
cd /d "%~dp0\.."
for %%f in (target\el-limoncito-*.jar) do set JAR=%%f
if "%JAR%"=="" (echo Ejecuta primero despliegue\instalar.bat & exit /b 1)
set PYTHON=python
if exist ia\.venv\Scripts\python.exe set PYTHON=ia\.venv\Scripts\python.exe
echo Iniciando El Limoncito en http://localhost:8080 (cierra esta ventana para detener)...
java -jar %JAR% --spring.profiles.active=produccion --limoncito.ia.python=%PYTHON%
