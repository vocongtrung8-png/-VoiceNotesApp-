#!/bin/bash
# Download and prepare whisper.cpp for Android build
# Run this script from the cpp directory: ./download_whisper.sh

set -e

WHISPER_DIR="whisper.cpp"
WHISPER_REPO="https://github.com/ggerganov/whisper.cpp.git"
WHISPER_TAG="v1.5.5"  # Stable release

echo "=== Downloading whisper.cpp ==="

if [ -d "$WHISPER_DIR" ]; then
    echo "whisper.cpp directory exists, updating..."
    cd "$WHISPER_DIR"
    git fetch origin
    git checkout "$WHISPER_TAG"
    cd ..
else
    echo "Cloning whisper.cpp..."
    git clone --branch "$WHISPER_TAG" --depth 1 "$WHISPER_REPO" "$WHISPER_DIR"
fi

echo "=== Applying Android build patches ==="

cd "$WHISPER_DIR"

# Patch CMakeLists.txt for Android compatibility
cat > CMakeLists.txt.android.patch << 'EOF'
--- a/CMakeLists.txt
+++ b/CMakeLists.txt
@@ -1,10 +1,15 @@
 cmake_minimum_required(VERSION 3.16)
 project(whisper LANGUAGES C CXX)
 
+# Android NDK compatibility
+if(ANDROID)
+    set(CMAKE_C_STANDARD 11)
+    set(CMAKE_CXX_STANDARD 17)
+    set(CMAKE_POSITION_INDEPENDENT_CODE ON)
+endif()
+
 option(WHISPER_BUILD_TESTS "Build tests" OFF)
 option(WHISPER_BUILD_EXAMPLES "Build examples" OFF)
 option(WHISPER_BUILD_SERVER "Build server" OFF)
@@ -50,6 +55,10 @@ if(WHISPER_OPENBLAS)
 endif()
 
+# Disable metal on Android
+if(ANDROID)
+    set(WHISPER_METAL OFF)
+endif()
+
 if(WHISPER_METAL)
     find_library(METAL Metal)
     if(METAL)
EOF

# Apply patch if needed
if grep -q "ANDROID" CMakeLists.txt; then
    echo "CMakeLists.txt already patched"
else
    patch -p1 < CMakeLists.txt.android.patch || echo "Patch failed, continuing anyway"
fi

# Create a minimal CMakeLists.txt for static library build
cat > CMakeLists.android.txt << 'EOF'
cmake_minimum_required(VERSION 3.16)
project(whisper_android LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# Source files for whisper library
set(WHISPER_SOURCES
    ggml.c
    ggml-alloc.c
    ggml-backend.c
    ggml-metal.m
    ggml-cpu/cpu.c
    ggml-cpu/ggml-cpu.c
    whisper.c
)

# Include directories
include_directories(include)

# Platform-specific sources
if(ANDROID)
    list(REMOVE_ITEM WHISPER_SOURCES "ggml-metal.m")
endif()

# Create static library
add_library(whisper_static STATIC ${WHISPER_SOURCES})

target_compile_options(whisper_static PRIVATE
    -DGGML_USE_CPU_INFO
    -DGGML_USE_LLAMAFILE
    -DWHISPER_USE_COREML=0
)

if(ANDROID)
    target_compile_options(whisper_static PRIVATE
        -DANDROID
        -D__ANDROID__
    )
endif()

# Install headers
install(FILES
    include/whisper.h
    DESTINATION include
)
EOF

echo "=== Build preparation complete ==="
echo "Run the following to build for Android:"
echo "  cd $WHISPER_DIR"
echo "  mkdir -p build_android"
echo "  cd build_android"
echo "  cmake -DCMAKE_TOOLCHAIN_FILE=\$ANDROID_NDK/build/cmake/android.toolchain.cmake \\"
echo "        -DANDROID_ABI=arm64-v8a \\"
echo "        -DANDROID_PLATFORM=android-24 \\"
echo "        -DCMAKE_BUILD_TYPE=Release .."
echo "  cmake --build . --config Release -j\$(nproc)"
echo ""
echo "Then copy libwhisper_static.a to your jniLibs or link in CMakeLists.txt"