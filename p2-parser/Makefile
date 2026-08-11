.PHONY: all build clean
all:	build
build:	lib/mojo.jar
	(cd src/mojo; ../../antlr.sh -visitor -lib ../../lib/mojo -o ../../build/mojo MojoParser.g4)
	javac -cp 'lib:lib/*' -sourcepath src:build -d bin src/mojo/absyn/Main.java
clean:
	rm -rf bin build output
