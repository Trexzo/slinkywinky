# R382: actual Java 8 Anti Debuff source event18 mutations on
# disposable player and potion objects; no live Forge/OS processes.
if(NOT PROJECT_ROOT OR NOT BUILD_ROOT OR NOT JAVA_COMPILER OR NOT JAVA_EXECUTABLE)
  message(FATAL_ERROR "Missing R382 Java8 source action inputs")
endif()
set(STAGE "${BUILD_ROOT}/r382-anti-debuff-field-actions")
file(MAKE_DIRECTORY "${STAGE}")
execute_process(COMMAND "${JAVA_COMPILER}" -source 8 -target 8 -encoding UTF-8
  -d "${STAGE}"
  "${PROJECT_ROOT}/java/dev/slinkywinky/AntiDebuffFieldActions.java"
  "${PROJECT_ROOT}/tests/java/dev/slinkywinky/AntiDebuffFieldActionsSmoke.java"
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0)
  message(FATAL_ERROR "R382 Java8 compilation failed: ${OUT} ${ERR}")
endif()
execute_process(COMMAND "${JAVA_EXECUTABLE}" -cp "${STAGE}"
  dev.slinkywinky.AntiDebuffFieldActionsSmoke
  RESULT_VARIABLE RC OUTPUT_VARIABLE OUT ERROR_VARIABLE ERR)
if(NOT RC EQUAL 0 OR
   NOT OUT MATCHES "R382_SOURCE_EVENT18_BLINDNESS_AND_NAUSEA_WRITES_PASS" OR
   NOT OUT MATCHES "R382_INDEPENDENT_FLAGS_AND_ABSENT_POTION_PASS" OR
   NOT OUT MATCHES "R382_WORLD_GENERATION_AND_PLAYER_OWNERSHIP_PASS" OR
   NOT OUT MATCHES "R382_FAILED_WRITE_RETRY_AND_OWNER_SHUTDOWN_PASS" OR
   NOT OUT MATCHES "R382_SOURCE_NO_RESTORE_BEHAVIOR_PASS")
  message(FATAL_ERROR "R382 Java8 Anti Debuff fields failed: ${OUT} ${ERR}")
endif()
message(STATUS "${OUT}")
