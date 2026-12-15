# Canonical optional first-party JNI bridge target declarations only.
# The existing JNI/JVM test registrations and original-reference source
# audits remain in root CMake, in their original conditional order.
# Included inside if(SLINKYWINKY_BUILD_JNI), in root directory scope.
  find_package(JNI REQUIRED)
  add_library(slinkywinky_jni SHARED src/jni_bridge.cpp src/bridge.cpp
    reference_compat/src/sprint_observation_jni.cpp
    reference_compat/src/r536_no_hit_delay_jni.cpp
    reference_compat/src/clutch_world_observation_jni.cpp
    reference_compat/src/relationship_roster_jni.cpp
    reference_compat/src/esp_world_snapshot_jni.cpp
    reference_compat/src/source_runtime_preview_jni.cpp)
  # R436: standalone CI-only JNI bridge for the exact Minecraft runTick
  # WorldClient.updateEntities call boundary. No original DLL/hook loaded.
  if(BUILD_TESTING)
    add_library(slinkywinky_r436_phase SHARED
      reference_compat/src/r436_real_world_phase_jni.cpp)
    target_include_directories(slinkywinky_r436_phase PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include ${JNI_INCLUDE_DIRS})
    target_link_libraries(slinkywinky_r436_phase PRIVATE Threads::Threads)
    target_compile_features(slinkywinky_r436_phase PRIVATE cxx_std_17)
  endif()
  target_compile_definitions(slinkywinky_jni PRIVATE SLINKYWINKY_BRIDGE_BUILD)
  target_link_libraries(slinkywinky_jni PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_jni PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include ${JNI_INCLUDE_DIRS})
