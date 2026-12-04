cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -Wno-macro-redefined")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/misc
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/core
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src/core/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/yaml/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/src/misc
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/third-part/hev-rbtree/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/third-part/hev-task-system/third-part/hev-rbtree/src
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
    hev-socks5-tunnel/third-part/hev-task-system/src/*.c
    hev-socks5-tunnel/third-part/hev-task-system/src/*/*.c
)

# 3. Rbtree sources (Now correctly inside task-system)
file(GLOB HEV_RBTREE_SOURCES 
    hev-socks5-tunnel/third-part/hev-task-system/third-part/hev-rbtree/src/*.c
)

# 4. lwip sources
file(GLOB_RECURSE LWIP_SOURCES 
    hev-socks5-tunnel/third-part/lwip/src/core/*.c
    hev-socks5-tunnel/third-part/lwip/src/netif/*.c
    hev-socks5-tunnel/third-part/lwip/src/api/*.c
)

# 5. yaml sources
file(GLOB YAML_SOURCES hev-socks5-tunnel/third-part/yaml/src/*.c)

add_library(hev-core STATIC
    ${HEV_SOCKS5_SOURCES}
    ${HEV_TASK_SYSTEM_SOURCES}
    ${HEV_RBTREE_SOURCES}
    ${LWIP_SOURCES}
    ${YAML_SOURCES}
)

add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
