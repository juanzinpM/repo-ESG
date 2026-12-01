#!/bin/sh
[ -d out ] || ./compilar.sh
java -cp "out:lib/*" br.unip.aps.metaesg.App metaesg.properties
