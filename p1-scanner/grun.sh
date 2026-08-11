#!/bin/bash
export CLASSPATH=bin:lib:lib/antlr-4.13.2-complete.jar
exec java org.antlr.v4.gui.TestRig "$@"
