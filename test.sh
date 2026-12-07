#!/usr/bin/env bash
set -e
JAVAC_BIN="${JAVAC_BIN:-$(command -v javac || echo /usr/local/opt/openjdk/bin/javac)}"
JAVA_BIN="${JAVA_BIN:-$(command -v java || echo /usr/local/opt/openjdk/bin/java)}"

mkdir -p out
find src -name "*.java" > out/sources.txt
"$JAVAC_BIN" -encoding UTF-8 -d out @out/sources.txt
"$JAVA_BIN" -cp out com.unirental.test.RentalTest
