@echo off
chcp 65001 >nul
if exist out rmdir /s /q out
if exist fontes.txt del fontes.txt
for /r src %%f in (*.java) do @echo "%%f">> fontes.txt
javac -encoding UTF-8 --release 17 -d out @fontes.txt
set ERRO=%ERRORLEVEL%
del fontes.txt
if %ERRO% neq 0 (echo Falha na compilacao. & exit /b %ERRO%)
echo Compilado com sucesso na pasta out\
