#!/bin/bash
export CLASSPATH='bin:lib:lib/*'
exec java -ea mojo.semant.Main "$@"
