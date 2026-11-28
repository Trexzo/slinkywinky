# R374: Java8 source-backed No Hurt Cam field action on disposable owners.
# No Minecraft, JNI, keyboard/mouse hook or native module is launched.
if(NOT PROJECT_ROOT OR NOT BUILD_ROOT OR NOT JAVA_COMPILER OR NOT JAVA_EXECUTABLE)
  message(FATAL_ERROR "Missing R374 Java8 inputs")
endif()
set(STAGE "${BUILD_ROOT}/r374-no-hurt-cam-field-owner")
file(MAKE_DIRECTORY "${STAGE}")
execute_process(COMMAND "${JAVA_COMPILER}" -source 8 -target 8 -encoding UTF-8
  -d "${STAGE}"
  "${PROJECT_ROOT}/java/dev/slinkywinky/NoHurtCamFieldActions.java"
  "${PROJECT_ROOT}/tests/java/dev/slinkywinky/NoHurtCamFieldActionsSmoke.java"
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0)
  message(FATAL_ERROR "R374 Java8 compilation failed: ${OUT} ${ERR}")
endif()
execute_process(COMMAND "${JAVA_EXECUTABLE}" -cp "${STAGE}"
  dev.slinkywinky.NoHurtCamFieldActionsSmoke
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0 OR
   NOT OUT MATCHES "R374_OWNER_THREAD_FIELD_LEASE_AND_UNLOAD_PASS" OR
   NOT OUT MATCHES "R374_IDENTITY_TRANSFER_REQUIRES_OLD_OWNER_CLEANUP_PASS" OR
   NOT OUT MATCHES "R374_FAILED_WRITE_RESTORE_RETRY_PASS" OR
   NOT OUT MATCHES "R375_SOURCE_ORDERED_PLAYER_HANDOFF_AND_RESTORE_PASS" OR
   NOT OUT MATCHES "R375_WRONG_OWNER_FAILED_RESTORE_AND_PHASE_REFUSAL_PASS" OR
   NOT OUT MATCHES "R377_STALE_PLAYER_RESTORATION_ONLY_PORT_PASS")
  message(FATAL_ERROR "R374 Java8 field action regression failed: ${OUT} ${ERR}")
endif()
message(STATUS "${OUT}")
