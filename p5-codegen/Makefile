.PHONY: all build clean
rwildcard=$(foreach d,$(wildcard $(1:=/*)),$(call rwildcard,$d,$2) $(filter $(subst *,%,$2),$d))
SRCS := $(call rwildcard,src,*.java)
all:	lib/mojo.jar
	javac -cp 'bin:lib/*' -d bin $(SRCS)
build: all
clean:
	rm -rf bin output
	find . -name "*~" -exec rm {} \;

UNAME_S := $(shell uname -s)
UNAME_M := $(shell uname -m)
ifeq ($(UNAME_S),Darwin)
  ifeq ($(UNAME_M),arm64)
    TARGET = arm64-osx
    CC     = gcc
    CFLAGS = -Wa,--noexecstack
  else
    TARGET = x64-osx
    CC     = gcc
    CFLAGS = --target=x86_64-apple-macos -Wa,--noexecstack
  endif
else
    TARGET = x64
    CC     = gcc
    CFLAGS = -z noexecstack
endif

tests/%.s: tests/%.mj
	@echo "Compiling mj file to s file"
	./mj.sh -main -target=$(TARGET) $<
bin/%:	tests/%.s
	$(CC) $(CFLAGS) -o $@ $<
