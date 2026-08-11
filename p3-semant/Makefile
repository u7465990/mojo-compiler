.PHONY: all build clean
all:	build
build:	lib/mojo.jar
	javac -cp 'lib:lib/*' -d bin src/mojo/*/*.java src/mojo/*/*/*.java
clean:
	rm -rf bin output
	find . -name "*~" -exec rm {} \;
