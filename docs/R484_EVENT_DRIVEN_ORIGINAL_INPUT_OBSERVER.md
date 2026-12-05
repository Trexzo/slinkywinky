# R484 — event-driven original vanilla input-observer completion

R240's opt-in read-only `ave.s()V` source diagnostic previously checked
its 64-entry/foreign-callback termination condition with 800 `sleep(10ms)`
iterations. The observer never suppressed original Minecraft input, but
that fixed polling delayed restoration and caused unnecessary wakeups.

The source admission and original input-body bytecode remain unchanged.
R484 allocates a fresh Java 8 `CountDownLatch` for every observation
epoch and only the admitted `onInputEntry` callback signals it:

- On the 64th owner-thread entry, signal completion immediately.
- On a foreign-thread or faulted observer callback, signal early refusal.
- With no qualifying entry, the supervisor still waits no more than eight
  seconds before stopping observation and verifying original bytecode
  restoration.
- `stopAndDrain` signals any waiter and disables future observation.
  A completed prior epoch cannot authorize the next one.
- The supervisor does not hold the synchronized observer monitor while
  blocking. It still removes the transformer and verifies bytecode
  restoration before releasing the process-wide attach gate.

The existing Java 8 disposable-class test
`r240_java8_original_input_entry_observation_fixture` now requires
the precise 64-entry threshold, no premature wake, a foreign callback
signal, fresh-epoch isolation, unchanged original method execution,
and the `R484_ORIGINAL_INPUT_EVENT_DRIVEN_RETIRE_JAVA8_PASS` receipt.

This improves the *diagnostic owner lifecycle only*. It does not route
LWJGL mouse/keyboard events to ClickGUI, authenticate physical input,
suppress gameplay consumers, enable a module, or verify original live
Minecraft parity. CI execution is distinct from an original-game run.
