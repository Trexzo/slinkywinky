# Maintained independent Windows GL11 presentation target and its
# isolated WGL/JNI test fixture registrations. The source order and all
# tests are preserved from the previous WIN32 root section.
# Scope: root CMake include inside if(WIN32); not a game hook.
  # R67: isolated native WGL fixed-function draw adapter. No hook/injector.
  add_library(slinkywinky_menu_gl11 STATIC src/windows_menu_gl11.cpp
    src/windows_menu_system_font.cpp
    src/windows_menu_overlay_host.cpp src/windows_retained_menu_preview.cpp
    src/windows_gui_module_click_fixture.cpp)
  target_include_directories(slinkywinky_menu_gl11 PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_menu_gl11 PUBLIC cxx_std_17)
  target_link_libraries(slinkywinky_menu_gl11 PUBLIC slinkywinky_core opengl32 gdi32)
  if(BUILD_TESTING)
    # R104: no Minecraft JVM/OS input. Isolated foreground/epoch/refusal
    # contract cannot authorize gameplay event capture.
    add_executable(slinkywinky_menu_focus_fence_tests
      tests/test_windows_menu_focus_fence.cpp)
    target_include_directories(slinkywinky_menu_focus_fence_tests PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/include)
    target_compile_features(slinkywinky_menu_focus_fence_tests PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_menu_focus_fence_tests PRIVATE user32 opengl32)
    add_test(NAME native_menu_focus_loss_rearm_no_input
      COMMAND slinkywinky_menu_focus_fence_tests)
    # Actual independent Win32/WGL desktop menu workload with
    # process CPU/RSS, C++ new-count and graphics handle evidence.
    add_executable(slinkywinky_desktop_application_metrics_tests
      tests/test_windows_standalone_preview_metrics.cpp)
    target_compile_features(slinkywinky_desktop_application_metrics_tests
      PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_desktop_application_metrics_tests
      PRIVATE slinkywinky_menu_gl11 opengl32 user32 gdi32 psapi)
    add_test(NAME windows_standalone_desktop_application_lifecycle_metrics
      COMMAND slinkywinky_desktop_application_metrics_tests)
    set_tests_properties(windows_standalone_desktop_application_lifecycle_metrics
      PROPERTIES TIMEOUT 60)
    add_executable(slinkywinky_gl11_state_tests tests/test_windows_menu_gl11.cpp)
    target_link_libraries(slinkywinky_gl11_state_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    if(SLINKYWINKY_BUILD_JNI)
      target_link_libraries(slinkywinky_gl11_state_tests PRIVATE slinkywinky_jni)
      target_include_directories(slinkywinky_gl11_state_tests PRIVATE ${JNI_INCLUDE_DIRS})
      target_compile_definitions(slinkywinky_gl11_state_tests PRIVATE SW_R91_TEST_JNI_OVERLAY=1)
    endif()
    add_test(NAME isolated_wgl_menu_state_restore COMMAND slinkywinky_gl11_state_tests)
    # R448: actual owned WGL frame, source-indexed Effects widget hits
    # and paired mouse-release-to-native-owner ACK. No Minecraft hook/JVM.
    add_executable(slinkywinky_r448_anti_debuff_effects_wgl_tests
      tests/test_r448_native_anti_debuff_effects_wgl.cpp)
    target_include_directories(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE
      "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include")
    target_link_libraries(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    target_compile_features(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE cxx_std_17)
    add_test(NAME r448_real_wgl_anti_debuff_effects_paired_native_ack
      COMMAND slinkywinky_r448_anti_debuff_effects_wgl_tests)
    set_tests_properties(
      r448_real_wgl_anti_debuff_effects_paired_native_ack
      PROPERTIES TIMEOUT 25)

    add_executable(slinkywinky_retained_pointer_tests
      tests/test_windows_retained_pointer.cpp)
    target_link_libraries(slinkywinky_retained_pointer_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    add_test(NAME native_retained_menu_source_mouse_transactions
      COMMAND slinkywinky_retained_pointer_tests)
      # R166: isolated Java8 JNI -> actual retained C++ WGL pointer
      # transaction. Separate DLL; never link it to production JNI/agent.
      if(SLINKYWINKY_BUILD_JNI)
        add_library(slinkywinky_r166_pointer_test_jni SHARED
          tests/r166_retained_pointer_jni.cpp)
        target_include_directories(slinkywinky_r166_pointer_test_jni
          PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
        target_link_libraries(slinkywinky_r166_pointer_test_jni PRIVATE
          slinkywinky_menu_gl11 opengl32 gdi32 user32)
        set_target_properties(slinkywinky_r166_pointer_test_jni PROPERTIES
          RUNTIME_OUTPUT_DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}/r166_disposable_only")
        add_test(NAME r166_java8_jni_to_retained_wgl_pointer_profile
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r166_pointer_jni.cmake)
        set_tests_properties(
          r166_java8_jni_to_retained_wgl_pointer_profile
          PROPERTIES TIMEOUT 40)
        add_test(NAME r167_java8_jni_recovered_slider_to_native_profile
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r167_slider_jni.cmake)
        set_tests_properties(
          r167_java8_jni_recovered_slider_to_native_profile
          PROPERTIES TIMEOUT 40)
        add_test(NAME r168_java8_jni_recovered_boolean_settings_paging
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r168_boolean_jni.cmake)
        set_tests_properties(
          r168_java8_jni_recovered_boolean_settings_paging
          PROPERTIES TIMEOUT 40)
        add_test(NAME r169_java8_jni_retained_dropdown_option_routing
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r169_dropdown_jni.cmake)
        set_tests_properties(
          r169_java8_jni_retained_dropdown_option_routing
          PROPERTIES TIMEOUT 40)
          add_test(NAME r175_java8_original_retained_passive_hover
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r175_passive_hover.cmake)
          set_tests_properties(
            r175_java8_original_retained_passive_hover
            PROPERTIES TIMEOUT 40)
          # R177: real GL11 pixel readback in the exact source tooltip
          # region. Disposable WGL/JNI fixture, never a production hook.
          add_test(NAME r177_java8_jni_source_tooltip_pixel_proof
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r177_tooltip_pixels.cmake)
          set_tests_properties(
            r177_java8_jni_source_tooltip_pixel_proof
            PROPERTIES TIMEOUT 45)
          # R179: source-indexed actual native GL11 slider rectangle and
          # foreground hover-hit counters. Disposable JNI test DLL only.
          add_test(NAME r179_java8_jni_native_exact_source_geometry
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r179_source_target_jni.cmake)
          set_tests_properties(
            r179_java8_jni_native_exact_source_geometry
            PROPERTIES TIMEOUT 45)
          # R182: synthetic foreground transitions on the actual retained
          # WGL renderer. The test DLL is separate from the production agent.
          add_test(NAME r182_java8_jni_native_focus_cycle
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r182_focus_jni.cmake)
          set_tests_properties(r182_java8_jni_native_focus_cycle
            PROPERTIES TIMEOUT 45)
          # R183: refusal is a third status, not an inferred background.
          add_test(NAME r183_java8_jni_native_exact_os_focus
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r183_focus_jni.cmake)
          set_tests_properties(r183_java8_jni_native_exact_os_focus
            PROPERTIES TIMEOUT 45)
          # R177: the source-only Java 8 receipt requires the attach
          # agent JAR, not merely the standalone JNI-preview DLL.
          # The JNI-only workflow has no slinkywinky_loader target.
          if(SLINKYWINKY_BUILD_ATTACH)
            add_test(NAME r176_java8_original_retained_hover_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r176_hover_receipt.cmake)
            set_tests_properties(
              r176_java8_original_retained_hover_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r178_java8_original_slider_hover_dwell_schedule
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r178_hover_schedule.cmake)
            set_tests_properties(
              r178_java8_original_slider_hover_dwell_schedule
              PROPERTIES TIMEOUT 40)
            add_test(NAME r179_java8_original_native_source_target_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r179_source_receipt.cmake)
            set_tests_properties(
              r179_java8_original_native_source_target_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r182_java8_original_native_focus_cycle_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r182_focus_receipt.cmake)
            set_tests_properties(r182_java8_original_native_focus_cycle_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r183_java8_original_exact_window_focus_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r183_focus_receipt.cmake)
            set_tests_properties(r183_java8_original_exact_window_focus_receipt
              PROPERTIES TIMEOUT 40)
          endif()
      endif()
    set_tests_properties(native_retained_menu_source_mouse_transactions
      PROPERTIES TIMEOUT 30)
    set_tests_properties(isolated_wgl_menu_state_restore PROPERTIES TIMEOUT 30)
  endif()
