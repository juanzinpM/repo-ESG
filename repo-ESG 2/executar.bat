@echo off
chcp 65001 >nul
if not exist out call compilar.bat
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "out;lib/*" br.unip.aps.metaesg.App metaesg.properties
