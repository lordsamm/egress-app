cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -D_GNU_SOURCE")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# 1. Recursively grab EVERY C file from all three repos
file(GLOB_RECURSE HEV_TASK_SYSTEM_SOURCES hev-task-system/*.c)
file(GLOB_RECURSE LWIP_SOURCES lwip/src/*.c)
file(GLOB_RECURSE HEV_SOCKS5_SOURCES hev-socks5-tunnel/src/*.c)

# 2. Exclude `main.c` and any test files so we don't get duplicate entry points
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/main\\\\.c$")
list(FILTER LWIP_SOURCES EXCLUDE REGEX ".*/test/.*")
list(FILTER HEV_TASK_SYSTEM_SOURCES EXCLUDE REGEX ".*/test/.*")
list(FILTER HEV_TASK_SYSTEM_SOURCES EXCLUDE REGEX ".*/demo/.*")

# 3. Throw everything into one giant static library
add_library(hev-core STATIC
    ${HEV_TASK_SYSTEM_SOURCES}
    ${LWIP_SOURCES}
    ${HEV_SOCKS5_SOURCES}
)

# 4. Tell CMake where the header files are
target_include_directories(hev-core PUBLIC
    hev-socks5-tunnel/src
    hev-task-system/include
    hev-task-system/src
    lwip/src/include
)

# 5. Build our JNI and link it to the giant library
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
