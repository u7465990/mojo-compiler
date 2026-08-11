.PHONY: all clean
rwildcard=$(foreach d,$(wildcard $(1:=/*)),$(call rwildcard,$d,$2) $(filter $(subst *,%,$2),$d))
SRCS := $(call rwildcard,src,*.java)
all:	lib/mojo.jar
	javac -cp 'bin:lib/*' -d bin $(SRCS)
clean:
	rm -rf bin output
	find . -name "*~" -exec rm {} \;
