cmake_minimum_required(VERSION 3.18.1)
project("egress")

# Removed -D_GNU_SOURCE to fix the NDK linux/in.h sockaddr_storage error
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -Wno-macro-redefined")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# 1. Include EVERY folder in the cloned repo that has a header file
file(GLOB_RECURSE TUNNEL_HEADERS "hev-socks5-tunnel/*.h")
foreach(header ${TUNNEL_HEADERS})
    get_filename_component(dir ${header} DIRECTORY)
    include_directories(${dir})
endforeach()

# 2. Glob EVERY C file in the repo
file(GLOB_RECURSE HEV_SOCKS5_SOURCES "hev-socks5-tunnel/*.c")

# 3. Remove the CLI main entry point and any tests
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/hev-main\\\\.c$")
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/test/.*")
list(FILTER HEV_SOCKS5_SOURCES EXCLUDE REGEX ".*/demo/.*")

# 4. Build the library
add_library(hev-core STATIC ${HEV_SOCKS5_SOURCES})

# 5. Build JNI
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
