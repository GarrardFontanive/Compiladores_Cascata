JAVAC := javac
JAVA := java
SRC := src
BUILD := build
MAIN := AutomatoReconhecedor
SOURCES := $(wildcard $(SRC)/*.java)

.PHONY: all compile run clean

all: compile

compile:
	@mkdir -p $(BUILD)
	$(JAVAC) -encoding UTF-8 -d $(BUILD) $(SOURCES)

run: compile
	$(JAVA) -cp $(BUILD) $(MAIN)

clean:
	rm -rf $(BUILD)
