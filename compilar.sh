#!/bin/sh
set -e
rm -rf out
javac -encoding UTF-8 --release 17 -d out $(find src -name "*.java")
echo "Compilado com sucesso na pasta out/"
