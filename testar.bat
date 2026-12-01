@echo off
chcp 65001 >nul
if exist out-test rmdir /s /q out-test
if exist fontes.txt del fontes.txt
for /r src %%f in (*.java) do @echo "%%f">> fontes.txt
for /r test %%f in (*.java) do @echo "%%f">> fontes.txt
javac -encoding UTF-8 --release 17 -d out-test @fontes.txt
set ERRO=%ERRORLEVEL%
del fontes.txt
if %ERRO% neq 0 exit /b %ERRO%
java -Dstdout.encoding=UTF-8 -cp out-test br.unip.aps.metaesg.Testes
