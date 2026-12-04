cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# 1. Compile hev-task-system (using its own CMakeLists.txt)
add_subdirectory(hev-task-system)

# 2. Compile lwip (using its own CMakeLists.txt)
add_subdirectory(lwip)
# hev-socks5-tunnel provides its own lwipopts.h config file
target_include_directories(lwip PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src)

# 3. Compile hev-socks5-tunnel (excluding main.c so we don't get a duplicate entry point)
file(GLOB HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/main\\\\.c$")

add_library(hev-socks5-tunnel STATIC ${HEV_SOCKS5_SOURCES})
target_include_directories(hev-socks5-tunnel PUBLIC 
    hev-socks5-tunnel/src
    hev-task-system/include
    hev-task-system/src
)
target_link_libraries(hev-socks5-tunnel hev-task-system lwip)

# 4. Build our JNI and link it
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni
        hev-socks5-tunnel
        log)
