cmake_minimum_required(VERSION 3.18.1)
project("egress")

# Add the missing YAML version macros along with the others
add_compile_definitions(
    LWIP_GSO=1 LWIP_TCP_GSO=1 LWIP_UDP_GSO=1 
    CONFIG_SCHED_CLOCK=1 
    CONFIG_MEMALLOC_SLICE_MAX_SIZE=4096 
    CONFIG_MEMALLOC_SLICE_ALIGN=4 
    CONFIG_MEMALLOC_SLICE_MAX_COUNT=100
    YAML_VERSION_STRING="0.2.5"
    YAML_VERSION_MAJOR=0
    YAML_VERSION_MINOR=2
    YAML_VERSION_PATCH=5
)

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -Wno-macro-redefined -include ${CMAKE_CURRENT_SOURCE_DIR}/lwipopts.h")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2 -include ${CMAKE_CURRENT_SOURCE_DIR}/lwipopts.h")

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/core
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/core/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/misc
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/yaml/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src/sys/unix
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src/arch/arm
)

# 1. Tunnel sources
file(GLOB HEV_SOCKS5_SOURCES 
    hev-socks5-tunnel/src/*.c
    hev-socks5-tunnel/src/core/*.c
    hev-socks5-tunnel/src/misc/*.c
)
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/hev-main\\\\.c$")

# 2. Task system sources
file(GLOB HEV_TASK_SYSTEM_SOURCES 
    hev-socks5-tunnel/third-part/hev-task-system/src/kern/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/kern/*/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/mem/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/mem/*/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/lib/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/lib/*/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/arch/arm/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/sys/unix/*.c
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
