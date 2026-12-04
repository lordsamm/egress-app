cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE -Wno-macro-redefined")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# Base includes
include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/src
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/hev-task-system/include
    ${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/hev-task-system/src
    ${CMAKE_CURRENT_SOURCE_DIR}/lwip/src/include
    ${CMAKE_CURRENT_SOURCE_DIR}/libyaml/include
)

# Brute force include EVERY folder with a header inside the tunnel repo
file(GLOB_RECURSE TUNNEL_HEADERS "${CMAKE_CURRENT_SOURCE_DIR}/hev-socks5-tunnel/*.h")
foreach(header ${TUNNEL_HEADERS})
    get_filename_component(dir ${header} DIRECTORY)
    include_directories(${dir})
endforeach()

# Glob sources
file(GLOB_RECURSE HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)
file(GLOB HEV_TASK_SYSTEM_SOURCES hev-socks5-tunnel/hev-task-system/src/*.c)
file(GLOB_RECURSE HEV_RBTREE_SOURCES hev-socks5-tunnel/hev-rbtree/*.c)

file(GLOB_RECURSE LWIP_SOURCES lwip/src/*.c)
file(GLOB_RECURSE YAML_SOURCES libyaml/src/*.c)

# Filter out tests
list(FILTER LWIP_SOURCES EXCLUDE REGEX ".*/test/.*")
list(FILTER HEV_RBTREE_SOURCES EXCLUDE REGEX ".*/test/.*")

add_library(hev-core STATIC
    ${HEV_TASK_SYSTEM_SOURCES}
    ${HEV_SOCKS5_SOURCES}
    ${HEV_RBTREE_SOURCES}
    ${LWIP_SOURCES}
    ${YAML_SOURCES}
)

add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
