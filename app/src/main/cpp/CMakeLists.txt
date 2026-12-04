cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/libyaml/include
)

file(GLOB HEV_TASK_SYSTEM_SOURCES hev-task-system/src/*.c)
file(GLOB_RECURSE HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)
file(GLOB_RECURSE LWIP_SOURCES lwip/src/*.c)
file(GLOB_RECURSE YAML_SOURCES libyaml/src/*.c)

# FIX: Match ANY file ending in 'main.c' (catches both main.c and hev-main.c)
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*main\\\\.c$")

list(FILTER LWIP_SOURCES EXCLUDE REGEX ".*/test/.*")

add_library(hev-core STATIC
    ${HEV_TASK_SYSTEM_SOURCES}
    ${HEV_SOCKS5_SOURCES}
    ${LWIP_SOURCES}
    ${YAML_SOURCES}
)

add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
