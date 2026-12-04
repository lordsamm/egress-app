cmake_minimum_required(VERSION 3.18.1)
project("egress")

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fPIC -O2 -Wno-macro-redefined")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fPIC -O2")

# 1. Find EVERY folder that has a .h file and add it to the include path
file(GLOB_RECURSE ALL_HEADERS "hev-socks5-tunnel/*.h")
foreach(header ${ALL_HEADERS})
    get_filename_component(dir ${header} DIRECTORY)
    include_directories(${dir})
endforeach()

# 2. Grab EVERY .c file in the entire repo
file(GLOB_RECURSE ALL_SOURCES "hev-socks5-tunnel/*.c")

# 3. Filter out the tests, demos, and the CLI main entry point
list(FILTER ALL_SOURCES EXCLUDE REGEX ".*/tests/.*")
list(FILTER ALL_SOURCES EXCLUDE REGEX ".*/test/.*")
list(FILTER ALL_SOURCES EXCLUDE REGEX ".*/demo/.*")
list(FILTER ALL_SOURCES EXCLUDE REGEX ".*/hev-main\\\\.c$")

# 4. Build the core library with exactly what is left
add_library(hev-core STATIC ${ALL_SOURCES})

# 5. Build JNI
add_library(egress-jni SHARED egress-jni.cpp)
target_link_libraries(egress-jni hev-core log)
