cmake_minimum_required(VERSION 3.22.1)
project(whisper_jni LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Android NDK toolchain settings
if(ANDROID)
    set(CMAKE_C_STANDARD 11)
    set(CMAKE_C_STANDARD_REQUIRED ON)
    set(CMAKE_POSITION_INDEPENDENT_CODE ON)
    set(CMAKE_ANDROID_NDK ${CMAKE_ANDROID_NDK})
endif()

# Whisper.cpp source directory (for headers)
set(WHISPER_SRC_DIR ${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp)

# Prebuilt static library from jniLibs
if(ANDROID_ABI)
    set(WHISPER_PREBUILT_DIR ${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI})
else()
    set(WHISPER_PREBUILT_DIR ${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/arm64-v8a)
endif()
set(WHISPER_STATIC_LIB ${WHISPER_PREBUILT_DIR}/libwhisper.a)

if(EXISTS ${WHISPER_STATIC_LIB})
    add_library(whisper_static STATIC IMPORTED)
    set_target_properties(whisper_static PROPERTIES
        IMPORTED_LOCATION ${WHISPER_STATIC_LIB}
    )
    # Only add include directories if they exist
    if(EXISTS ${WHISPER_SRC_DIR}/include)
        target_include_directories(whisper_static INTERFACE ${WHISPER_SRC_DIR}/include)
    endif()
    message(STATUS "Using prebuilt whisper library: ${WHISPER_STATIC_LIB}")
else()
    message(FATAL_ERROR "Prebuilt whisper library not found at ${WHISPER_STATIC_LIB}. Please build it first.")
endif()

# JNI wrapper library
add_library(whisper_jni SHARED
    src/whisper_jni.cpp
)

target_include_directories(whisper_jni PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include
)

# Add whisper include if exists
if(EXISTS ${WHISPER_SRC_DIR}/include)
    target_include_directories(whisper_jni PRIVATE ${WHISPER_SRC_DIR}/include)
endif()

# Link whisper library
target_link_libraries(whisper_jni PRIVATE whisper_static)

# Android log library (only for Android builds)
if(ANDROID)
    find_library(log_lib log)
    target_link_libraries(whisper_jni PRIVATE ${log_lib})
endif()

# Compile options for JNI wrapper
target_compile_options(whisper_jni PRIVATE
    -Wall -Wextra -Wno-unused-parameter
)

if(ANDROID)
    target_compile_options(whisper_jni PRIVATE -DANDROID -D__ANDROID__)
endif()

# Strip symbols in release
set_target_properties(whisper_jni PROPERTIES
    CXX_VISIBILITY_PRESET hidden
    VISIBILITY_INLINES_HIDDEN ON
    ANDROID_STL c++_shared
)