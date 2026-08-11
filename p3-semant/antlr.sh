#!/bin/bash
DIR="$( cd "$( dirname "$0" )" && pwd )"
export CLASSPATH='$DIR/lib/*'
exec java -jar $DIR/lib/antlr-4.13.2-complete.jar "$@"
