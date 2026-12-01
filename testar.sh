#!/bin/sh
set -e
rm -rf out-test
javac -encoding UTF-8 --release 17 -d out-test $(find src test -name "*.java")
java -cp out-test br.unip.aps.metaesg.Testes
