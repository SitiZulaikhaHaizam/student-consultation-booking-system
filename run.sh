#!/bin/sh
# Compile and run SCBS (needs JDK 17 or newer)
cd "$(dirname "$0")"
mkdir -p out
javac -cp "lib/*" -sourcepath src -d out src/Main.java && java -cp "out:lib/*" Main
