cmake_minimum_required(VERSION 3.22.1)
project(kortex_core VERSION 1.0.0 LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

include(FetchContent)

option(KORTEX_FETCH_DEPS "Fetch upstream native dependencies via FetchContent" ON)
option(KORTEX_ENABLE_VULKAN "Enable llama.cpp Vulkan backend for Adreno 660" ON)
option(KORTEX_BUILD_VERIFIERD "Build standalone apocrypha-verifierd binary" OFF)

set(KORTEX_STRICT_CXX_FLAGS
    -std=c++20
    -fno-exceptions
    -fno-rtti
    -Wall
    -Wextra
    -Werror
    -Wno-unused-parameter
    -O3
    -ffunction-sections
    -fdata-sections
)

if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|arm64")
    list(APPEND KORTEX_STRICT_CXX_FLAGS -march=armv8.2-a+fp16+dotprod)
endif()

if(KORTEX_FETCH_DEPS)
    FetchContent_Declare(
        cordis_cpp
        GIT_REPOSITORY https://github.com/arrBisto/Cordis-cpp.git
        GIT_TAG main
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        apocrypha_cpp
        GIT_REPOSITORY https://github.com/arrBisto/apocrypha-cpp.git
        GIT_TAG main
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        llama_cpp
        GIT_REPOSITORY https://github.com/ggml-org/llama.cpp.git
        GIT_TAG master
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        symengine
        GIT_REPOSITORY https://github.com/symengine/symengine.git
        GIT_TAG master
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        libsodium
        GIT_REPOSITORY https://github.com/jedisct1/libsodium.git
        GIT_TAG stable
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        tree_sitter
        GIT_REPOSITORY https://github.com/tree-sitter/tree-sitter.git
        GIT_TAG master
        GIT_SHALLOW TRUE
    )
    FetchContent_Declare(
        libgit2
        GIT_REPOSITORY https://github.com/libgit2/libgit2.git
        GIT_TAG main
        GIT_SHALLOW TRUE
    )

    set(GGML_VULKAN ${KORTEX_ENABLE_VULKAN} CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
    set(BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

    FetchContent_MakeAvailable(
        cordis_cpp
        apocrypha_cpp
        llama_cpp
        symengine
        libsodium
        tree_sitter
        libgit2
    )
endif()

set(KORTEX_CORE_SOURCES
    native-core/src/iridium_compiler.cpp
    native-core/src/arm64_emitter.cpp
    native-core/src/simhash_cache.cpp
    native-core/src/blackbox_vault.cpp
    native-core/src/streaming_watchdog.cpp
)

add_library(kortex_core SHARED ${KORTEX_CORE_SOURCES})

target_include_directories(kortex_core
    PUBLIC
        ${CMAKE_CURRENT_SOURCE_DIR}/native-core/include
)

target_compile_options(kortex_core PRIVATE ${KORTEX_STRICT_CXX_FLAGS})

target_link_options(kortex_core PRIVATE
    -Wl,--gc-sections
    -Wl,--exclude-libs,ALL
)

set(KORTEX_CRAFT_LIB ${CMAKE_CURRENT_SOURCE_DIR}/rust-craft/target/aarch64-linux-android/release/libcraft_bridge.a)
if(EXISTS ${KORTEX_CRAFT_LIB})
    add_library(craft_bridge STATIC IMPORTED GLOBAL)
    set_target_properties(craft_bridge PROPERTIES IMPORTED_LOCATION ${KORTEX_CRAFT_LIB})
    target_link_libraries(kortex_core PRIVATE craft_bridge)
endif()

if(ANDROID)
    target_link_libraries(kortex_core PRIVATE log android m)
else()
    target_link_libraries(kortex_core PRIVATE pthread m)
endif()

if(KORTEX_FETCH_DEPS)
    target_link_libraries(kortex_core PRIVATE llama)
endif()
