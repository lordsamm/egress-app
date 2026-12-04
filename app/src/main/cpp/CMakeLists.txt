cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# Glob sources from both libraries
file(GLOB HEV_TASK_SYSTEM_SOURCES hev-socks5-tunnel/hev-task-system/src/*.c)
file(GLOB HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)

# Exclude main.c from hev-socks5-tunnel (we don't want the CLI entry point in our library)
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/main\\\\.c$")

# Build as a single static library
add_library(hev-socks5-tunnel STATIC 
    ${HEV_TASK_SYSTEM_SOURCES}
    ${HEV_SOCKS5_SOURCES}
)

target_include_directories(hev-socks5-tunnel PUBLIC 
    hev-socks5-tunnel/src
    hev-socks5-tunnel/hev-task-system/include
    hev-socks5-tunnel/hev-task-system/src
)

# Build our JNI and link it
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni
        hev-socks5-tunnel
        log)
