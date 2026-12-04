cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# Force include paths globally so lwip can find hev's custom lwipopts.h
include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/lwip/src/include
)

# 1. Grab ONLY the src directories
file(GLOB HEV_TASK_SYSTEM_SOURCES hev-task-system/src/*.c)
file(GLOB HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)

list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/main\\\\.c$")

# 2. Grab lwip sources
file(GLOB_RECURSE LWIP_SOURCES lwip/src/*.c)
list(FILTER LWIP_SOURCES EXCLUDE REGEX ".*/test/.*")

# 3. Add to library
add_library(hev-core STATIC
    ${HEV_TASK_SYSTEM_SOURCES}
    ${LWIP_SOURCES}
    ${HEV_SOCKS5_SOURCES}
)

# 4. JNI
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
