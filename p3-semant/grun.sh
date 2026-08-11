#!/bin/bash
export CLASSPATH='bin:lib:lib/*'
exec java org.antlr.v4.gui.TestRig "$@"
