cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# 1. Compile lwip
file(GLOB LWIP_SOURCES 
    lwip/src/core/*.c 
    lwip/src/core/ipv4/*.c
    lwip/src/core/ipv6/*.c
    lwip/src/netif/*.c
)
add_library(lwip STATIC ${LWIP_SOURCES})
# hev-socks5-tunnel provides its own lwipopts.h
target_include_directories(lwip PUBLIC 
    lwip/src/include 
    hev-socks5-tunnel/src
)

# 2. Compile hev-task-system
file(GLOB HEV_TASK_SYSTEM_SOURCES hev-task-system/src/*.c)
add_library(hev-task-system STATIC ${HEV_TASK_SYSTEM_SOURCES})
target_include_directories(hev-task-system PUBLIC 
    hev-task-system/include
    hev-task-system/src
)

# 3. Compile hev-socks5-tunnel
file(GLOB HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)
# Exclude the CLI entry point
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/main\\\\.c$")

add_library(hev-socks5-tunnel STATIC ${HEV_SOCKS5_SOURCES})
target_include_directories(hev-socks5-tunnel PUBLIC 
    hev-socks5-tunnel/src
)
target_link_libraries(hev-socks5-tunnel hev-task-system lwip)

# 4. Build our JNI and link it
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni
        hev-socks5-tunnel
        log)
