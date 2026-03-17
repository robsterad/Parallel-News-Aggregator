JAVAC = javac
JAVA  = java
SRC_DIR = .
OUT_DIR = binaries
LIB_DIR = ./lib

SOURCES := $(shell find $(SRC_DIR) -name "*.java")

CLASSPATH = $(OUT_DIR):$(LIB_DIR)/*

build:
	@mkdir -p $(OUT_DIR)
	$(JAVAC) -cp "$(LIB_DIR)/*" -d $(OUT_DIR) $(SOURCES)

run: build
	$(JAVA) -cp $(CLASSPATH) Tema1 $(ARGS)


clean:
	@rm -rf $(OUT_DIR)

.PHONY: build run clean
