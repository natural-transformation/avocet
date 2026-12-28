# Reviewing the renderer optimizations

Start with the [tape writer](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala#L129)
and [snapshot reader](core/shared/src/main/scala/levsha/impl/internal/TapeValidator.scala#L44).
The main risk is that they disagree about the same tree. A false match could
hide a real change. An unnecessary descent into a previously identical
subtree can emit spurious callbacks for duplicate attributes.

The base is `ccf10c8`, which already includes [PR #6](https://github.com/natural-transformation/avocet/pull/6).
This branch keeps its [attribute index](core/shared/src/main/scala/levsha/impl/internal/AttrIndex.scala)
and trim policy. The fixed-size index in the early experiments was dropped.
For a code-only diff, use `git diff ccf10c8...HEAD -- core`.

## 1. Follow one node through write and restore

Use `div(clazz := "item", p("s121742"))` from the
[old v2 snapshot test](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L466).

- [ ] Compare the writer's `openNode`, `setAttrOrStyle`, `addTextNode` and
  `closeNode` with the corresponding cases in `validateAndRehash`.
  Both paths use [the same field hashes](core/shared/src/main/scala/levsha/impl/internal/Hashing.scala#L37)
  and [fold a completed child into its parent once](core/shared/src/main/scala/levsha/impl/HashBuilder.scala#L43).
  Check that namespaces and the style flag still distinguish keys.
- [ ] Check that [restore](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala#L361)
  updates both private tape copies, leaves the input bytes and cursors alone
  and checks each stored length before using it. The field layout stays v2.
  An unchanged render should emit nothing. Changing just the text to
  `s143709` should emit one text update at `1_1_1`.
- [ ] Check stale sums on the [finalized current tape](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L429)
  and the [saved baseline](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L448).
  With the same three `class` entries on both sides, the restored subtree
  should still be skipped. Neither repair should modify the caller's snapshot.

## 2. Try to make unequal data compare equal

- [ ] Follow the skip decision in [diffLoop](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala#L453)
  through `regionsEqual`. Equal hashes and lengths still require exact bytes.
  The [collision fixtures](core/shared/src/test/scala/levsha/HashCollisionFixtures.scala)
  include equal-length strings so the length check alone cannot pass the test.
- [ ] Compare the [JVM](core/jvm/src/main/scala/levsha/impl/internal/TapeComparison.scala)
  and [Scala.js](core/js/src/main/scala/levsha/impl/internal/TapeComparison.scala) implementations.
  The JVM must include each slice's array offset. Scala.js must compare the
  final one to three bytes after its word loop. Neither may advance a cursor.
  The [unaligned text test](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L139)
  changes each of the last two bytes independently with the hash left intact.
- [ ] In [compareAttrs](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala#L707),
  only two empty lists can skip both lookup passes. Both cursors must consume
  `LAST_ATTR`. For nonempty lists, check first-match handling, removals
  before sets, child positions and [retry after a callback throws](core/shared/src/test/scala/levsha/AttributeDiffTest.scala).

## 3. Check state and serialized output

| Area | What to verify | Regression tests |
| --- | --- | --- |
| [Name validation](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala#L102) | Validate names before checking state, then cache each kind only after a successful write. The first tag after a swap stays cached. Rejected calls cannot refill the cache after finalization. | [Name reuse](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L76) and [cache lifecycle](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala#L330) |
| [Positional IDs](core/shared/src/main/scala/levsha/IdBuilder.scala) | A temporary parent lookup preserves the child counter. A real pop clears it. Snapshots own a copy of the active prefix, and reset also clears hidden levels. | [IdBuilderTest](core/shared/src/test/scala/levsha/IdBuilderTest.scala) |
| [XHTML escaping](core/shared/src/main/scala/levsha/impl/XhtmlRenderContext.scala#L133) and [HTML5 closing tags](core/shared/src/main/scala/levsha/impl/Html5RenderContext.scala#L30) | Adjacent escapes, Unicode, empty values and trailing spans survive in text, styles and attributes. Check case-sensitive void tags and custom line breaks. | [XhtmlRenderContextTest](core/shared/src/test/scala/levsha/XhtmlRenderContextTest.scala) |

## 4. Verify the performance claim

Read the [comparison with current main](bench/EXPERIMENTS.md#comparison-with-current-main)
first. The original experiment used an earlier base. Keep the ten existing
workloads separate from the [500-row task list](bench/src/main/scala/levsha/benchmark/TaskListBenchmark.scala).
For each workload divide the base mean time by the candidate mean time, then
take the geometric mean of the ten ratios. Check the individual results too.

The JVM benchmarks measure the renderer and counting callbacks. Browser
tests cover behavior. Neither measures end-to-end browser latency. Separate
the [JVM allocation guard](core/jvm/src/test/scala/levsha/AllocationGuardTest.scala)
from retained storage and the extra work of restoring a snapshot.

## Run the checks

From the repository root in a standard clone, run

```sh
nix develop . --no-write-lock-file --command sbt +test domFixture/fastLinkJS bench/compile
nix develop .#browser --no-write-lock-file --command bash scripts/test-dom-fixture.sh
```

For the matched benchmark command, CSV calculation and linked-worktree
setup, see [the experiment log](bench/EXPERIMENTS.md#reproduction).
