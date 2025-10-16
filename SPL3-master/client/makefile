# Compiler and flags
CXX := g++
CFLAGS := -c -Wall -Weffc++ -g -std=c++17 -Iinclude
LDFLAGS := -lboost_system -lpthread

# Directories
SRC_DIR := src
BIN_DIR := bin

# Source files
SRCS := $(wildcard $(SRC_DIR)/*.cpp)
OBJS := $(patsubst $(SRC_DIR)/%.cpp, $(BIN_DIR)/%.o, $(SRCS))

# Specific object files for each executable
STOMP_CLIENT_OBJS := $(BIN_DIR)/StompClient.o $(filter-out $(BIN_DIR)/echoClient.o, $(OBJS))
ECHO_CLIENT_OBJS := $(BIN_DIR)/echoClient.o $(filter-out $(BIN_DIR)/StompClient.o, $(OBJS))

# Targets
TARGET1 := $(BIN_DIR)/StompClient
TARGET2 := $(BIN_DIR)/EchoClient

all: $(TARGET1) $(TARGET2)

# Compile StompClient separately
$(TARGET1): $(STOMP_CLIENT_OBJS)
	$(CXX) -o $@ $^ $(LDFLAGS)

# Compile EchoClient separately
$(TARGET2): $(ECHO_CLIENT_OBJS)
	$(CXX) -o $@ $^ $(LDFLAGS)

# Rule for compiling all .cpp files into .o files
$(BIN_DIR)/%.o: $(SRC_DIR)/%.cpp
	@mkdir -p $(BIN_DIR)
	$(CXX) $(CFLAGS) -o $@ $<

clean:
	rm -f $(BIN_DIR)/*.o $(TARGET1) $(TARGET2)
