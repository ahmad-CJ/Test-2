cmake_minimum_required(VERSION 3.22.1)
project(cadnative C CXX)
set(LDWG ${CMAKE_SOURCE_DIR}/libredwg-src)
set(DWG2DXF ${LDWG}/programs/dwg2dxf.c)
# Reuse LibreDWG's own dwg2dxf tool as a function: main -> dwg2dxf_main
set_source_files_properties(${DWG2DXF} PROPERTIES COMPILE_DEFINITIONS "main=dwg2dxf_main;HAVE_CONFIG_H")
add_library(cadnative SHARED native.cpp ${DWG2DXF})
target_include_directories(cadnative PRIVATE ${LDWG} ${LDWG}/src ${LDWG}/include ${LDWG}/programs)
target_compile_options(cadnative PRIVATE -w)
target_link_libraries(cadnative ${CMAKE_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/libredwg.a log m)
# Google Play requires 16 KB page-size compatible native libraries
target_link_options(cadnative PRIVATE -Wl,-z,max-page-size=16384)
