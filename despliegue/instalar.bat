@echo off
REM Instala El Limoncito en Windows (Sprint 5).
REM Uso, desde la carpeta del proyecto:  despliegue\instalar.bat
cd /d "%~dp0\.."
echo 1/4 Revisando Java 17 o posterior...
java -version || (echo Instala Java 17 desde https://adoptium.net & exit /b 1)
echo 2/4 Revisando PostgreSQL...
where psql >nul 2>nul || (echo Agrega la carpeta bin de PostgreSQL al PATH & exit /b 1)
if "%DB_USUARIO%"=="" set DB_USUARIO=postgres
psql -U %DB_USUARIO% -h localhost -lqt | findstr /c:"el_limoncito" >nul || createdb -U %DB_USUARIO% -h localhost el_limoncito
echo 3/4 Instalando las bibliotecas de Python...
python -m venv ia\.venv
ia\.venv\Scripts\pip install -q -r ia\requirements.txt
echo 4/4 Compilando la plataforma...
call mvn -q -DskipTests package
if not exist respaldos mkdir respaldos
if not exist logs mkdir logs
echo Listo. Para iniciar: despliegue\iniciar.bat
