.PHONY: all build clean
all:	build
ANTLR_JAR = lib/antlr-4.13.2-complete.jar
build:
	(cd src/mojo; java -jar ../../$(ANTLR_JAR) -o ../../build/mojo MojoLexer.g4)
	javac -cp $(ANTLR_JAR) -d bin build/mojo/*.java
clean:
	rm -rf bin build output
