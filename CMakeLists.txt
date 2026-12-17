cmake_minimum_required(VERSION 3.20)

# Keep the dylib loadable on older macOS releases; without this it inherits the build machine's version.
# Must be set before project(), where APPLE is not defined yet.
if(CMAKE_HOST_SYSTEM_NAME STREQUAL "Darwin" AND NOT CMAKE_OSX_DEPLOYMENT_TARGET)
    set(CMAKE_OSX_DEPLOYMENT_TARGET "11.0" CACHE STRING "Minimum macOS version")
endif()
project(JvmContext)

set(CMAKE_CXX_STANDARD 17)


find_package(JNI REQUIRED)

add_library(JvmContext SHARED library.cpp)

target_include_directories(JvmContext PRIVATE ${JNI_INCLUDE_DIRS})

if(WIN32)
    if(MSVC)
        set_target_properties(JvmContext PROPERTIES MSVC_RUNTIME_LIBRARY "MultiThreaded")
    elseif(CMAKE_COMPILER_IS_GNUCXX OR CMAKE_CXX_COMPILER_ID MATCHES "GNU")
        target_link_options(JvmContext PRIVATE "-static" "-static-libgcc" "-static-libstdc++")
    endif()
endif()

# Linux: bundle the C++ runtime so the library only needs the system glibc (the release build runs on
# manylinux_2_28, i.e. glibc 2.28), not the libstdc++ of the machine that built it.
if(UNIX AND NOT APPLE)
    target_link_options(JvmContext PRIVATE "-static-libstdc++" "-static-libgcc")
endif()

if(APPLE)
    add_custom_command(TARGET JvmContext POST_BUILD
            COMMAND codesign --force --sign - "$<TARGET_FILE:JvmContext>"
            COMMENT "Ad-hoc signing $<TARGET_FILE_NAME:JvmContext>"
    )
endif()