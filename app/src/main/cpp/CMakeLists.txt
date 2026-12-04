cmake_minimum_required(VERSION 3.18.1)
project("egress")

# Force lwipopts.h to be included before EVERY file
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -Wno-macro-redefined -include ${CMAKE_CURRENT_SOURCE_DIR}/lwipopts.h")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2 -include ${CMAKE_CURRENT_SOURCE_DIR}/lwipopts.h")

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/yaml/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/include
)

file(GLOB_RECURSE INTERNAL_HEADERS 
    "${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/*.h"
    "${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src/*.h"
)

foreach(header ${INTERNAL_HEADERS})
    get_filename_component(dir ${header} DIRECTORY)
    include_directories(${dir})
endforeach()

# 1. Tunnel sources
file(GLOB HEV_SOCKS5_SOURCES 
    hev-socks5-tunnel/src/*.c
    hev-socks5-tunnel/src/core/*.c
    hev-socks5-tunnel/src/misc/*.c
)
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/hev-main\\\\.c$")

# 2. Task system sources
file(GLOB_RECURSE HEV_TASK_SYSTEM_SOURCES 
    hev-socks5-tunnel/third-part/hev-task-system/src/*.c
)

# 3. lwip sources
file(GLOB_RECURSE LWIP_SOURCES 
    hev-socks5-tunnel/third-part/lwip/src/core/*.c
    hev-socks5-tunnel/third-part/lwip/src/netif/*.c
    hev-socks5-tunnel/third-part/lwip/src/api/*.c
)

# 4. yaml sources
file(GLOB YAML_SOURCES hev-socks5-tunnel/third-part/yaml/src/*.c)

add_library(hev-core STATIC
    ${HEV_SOCKS5_SOURCES}
    ${HEV_TASK_SYSTEM_SOURCES}
    ${LWIP_SOURCES}
    ${YAML_SOURCES}
)

add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
