#!/bin/bash
export CLASSPATH='bin:lib:lib/*'
exec java -ea mojo.translate.Main -main -target=interp "$@"
