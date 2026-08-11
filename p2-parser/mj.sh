#!/bin/bash
export CLASSPATH='bin:lib:lib/*'
exec java mojo.absyn.Main "$@"
