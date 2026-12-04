cmake_minimum_required(VERSION 3.18.1)
project("egress")

# Ignore the lwip macro warnings
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE -Wno-macro-redefined")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# Add ALL possible subdirectories to the include path
include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/misc
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/core
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/libyaml/include
)

# Glob the sources
file(GLOB HEV_TASK_SYSTEM_SOURCES hev-task-system/src/*.c)
file(GLOB_RECURSE HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)
file(GLOB_RECURSE LWIP_SOURCES lwip/src/*.c)
file(GLOB_RECURSE YAML_SOURCES libyaml/src/*.c)

# EXPLICITLY remove the CLI main entry point
list(REMOVE_ITEM HEV_SOCKS5_SOURCES "${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/hev-main.c")

# Remove lwip tests
list(FILTER LWIP_SOURCES EXCLUDE REGEX ".*/test/.*")

# Build the core library
add_library(hev-core STATIC
    ${HEV_TASK_SYSTEM_SOURCES}
    ${HEV_SOCKS5_SOURCES}
    ${LWIP_SOURCES}
    ${YAML_SOURCES}
)

# Build JNI
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
