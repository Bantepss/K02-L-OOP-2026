# Nangor Blast - otomatisasi kompilasi, build, menjalankan, dan membersihkan program.
# Kebutuhan: JDK 21 dan GNU Make. Kode sumber berada di folder src (package nangorblast).

SRC_DIR   := src
BUILD_DIR := build
MAIN      := nangorblast.Main
SOURCES   := $(shell find $(SRC_DIR) -name '*.java' 2>/dev/null)

.PHONY: all build run gui clean

all: build

build:
ifeq ($(strip $(SOURCES)),)
	@echo "Belum ada source code di $(SRC_DIR)/."
else
	@mkdir -p $(BUILD_DIR)
	javac -d $(BUILD_DIR) $(SOURCES)
endif

run: build
ifeq ($(strip $(SOURCES)),)
	@echo "Belum ada program yang dapat dijalankan."
else
	java -cp $(BUILD_DIR) $(MAIN) $(MAP)
endif

# Versi GUI (Swing). Map lain: make gui MAP=config/custom/nama.txt
gui: build
	java -Dsun.java2d.opengl=true -cp $(BUILD_DIR) nangorblast.gui.GuiMain $(MAP)

clean:
	rm -rf $(BUILD_DIR)
