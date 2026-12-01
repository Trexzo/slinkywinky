# R378: Java8 source-reference render phase and bounded old-player cleanup.
if(NOT PROJECT_ROOT OR NOT BUILD_ROOT OR NOT JAVA_COMPILER OR NOT JAVA_EXECUTABLE)
  message(FATAL_ERROR "Missing R378 Java8 test inputs")
endif()
set(STAGE "${BUILD_ROOT}/r378-no-hurt-cam-render-phase")
file(MAKE_DIRECTORY "${STAGE}")
execute_process(COMMAND "${JAVA_COMPILER}" -source 8 -target 8 -encoding UTF-8
  -d "${STAGE}"
  "${PROJECT_ROOT}/java/dev/slinkywinky/NoHurtCamFieldActions.java"
  "${PROJECT_ROOT}/java/dev/slinkywinky/NoHurtCamRenderLease.java"
  "${PROJECT_ROOT}/tests/java/dev/slinkywinky/NoHurtCamRenderLeaseSmoke.java"
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0)
  message(FATAL_ERROR "R378 Java8 compile failed: ${OUT} ${ERR}")
endif()
execute_process(COMMAND "${JAVA_EXECUTABLE}" -cp "${STAGE}"
  dev.slinkywinky.NoHurtCamRenderLeaseSmoke
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0 OR
   NOT OUT MATCHES "R378_RENDER_START_BEFORE_END_SOURCE_SENTINEL_LIFETIME_PASS" OR
   NOT OUT MATCHES "R378_RENDER_PERMISSION_CLEANUP_IDENTITY_AND_BOUNDS_PASS" OR
   NOT OUT MATCHES "R378_WORLD_SWAP_OLD_OWNER_FIRST_AND_CONCURRENT_FIELD_PASS" OR
   NOT OUT MATCHES "R378_SKIPPED_RENDER_END_RECOVERY_PASS" OR
   NOT OUT MATCHES "R378_FAILED_OLD_RESTORE_RETRY_WITHOUT_NEW_WRITES_PASS" OR
   NOT OUT MATCHES "R378_RENDER_THREAD_AND_CLEAN_SHUTDOWN_PASS")
  message(FATAL_ERROR "R378 render lifecycle regression failed: ${OUT} ${ERR}")
endif()
message(STATUS "${OUT}")
