# Mainline integration of outstanding ClickGUI changes

PR #5 now incorporates the concrete R179 five-point source-slider
hardening from independent draft PR #3: center and four interior
rectangle corners must all hit exactly the same recovered native
widget. The existing JNI and renderer-neutral tests are updated to
exercise those points at the original 854×480 size and other viewports.

PR #5 also adopts the read-only R396 staging workflow from PR #2.
The old R395 workflow attempted to push to the already-existing
integration/r395-gui-gameplay-staging branch and requested repository
write permissions. R396 runs only inside an isolated worktree and
uploads its result as review artifacts without modifying any ref.

These changes reconcile missing side-branch fixes in the main
reconstruction tree; they do not enable gameplay modules or establish
original Slinky commercial parity. Side PRs remain unmerged.
