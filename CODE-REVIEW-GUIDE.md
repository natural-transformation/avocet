# Reviewing the renderer optimizations

Start with the [tape writer](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala)
and [snapshot reader](core/shared/src/main/scala/levsha/impl/internal/TapeValidator.scala).
The main risk is that they disagree about the same tree. A false match could
hide a real change. An unnecessary descent into a previously identical
subtree can emit spurious callbacks for duplicate attributes.

The base is `ccf10c8`, which already includes [PR #6](https://github.com/natural-transformation/avocet/pull/6).
This branch keeps its [attribute index](core/shared/src/main/scala/levsha/impl/internal/AttrIndex.scala)
and trim policy. The fixed-size index in the early experiments was dropped.
For a code-only diff, use `git diff ccf10c8...HEAD -- core`.

## 1. Follow one node through write and restore

Start with the `save and restore` group in
[DiffRenderContextRegressionTest](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala).

- [ ] Compare the writer's `openNode`, `setAttrOrStyle`, `addTextNode` and
  `closeNode` with the corresponding cases in `validateAndRehash`.
  Both paths use [the same field hashes](core/shared/src/main/scala/levsha/impl/internal/Hashing.scala)
  and [fold a completed child into its parent once](core/shared/src/main/scala/levsha/impl/HashBuilder.scala).
  Check that namespaces and the style flag still distinguish keys.
- [ ] Check the [byte-oriented API test](core/shared/src/test/scala/levsha/HashBuilderTest.scala).
  Existing callers of `hashAttrs` and `hashText` can still hash unsigned byte
  ranges without changing the tape position.
- [ ] In `restore rebuilds the writer's sums for every record kind`, compare
  the entire snapshot before and after restore. The two tapes contain
  different text, the same name as a style and an attribute, an XLink
  attribute and nested SVG tags. An unnecessary descent can produce the
  right callbacks even when the sums differ, so check the bytes directly.
- [ ] Check that [restore](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala)
  updates both private tape copies, leaves the input bytes and cursors alone
  and checks each stored length before using it. The old v2 fixture contains
  `div(clazz := "item", p("s121742"))`. An unchanged render should emit
  nothing. Changing just the text to
  `s143709` should emit one text update at `1_1_1`.
- [ ] Check stale sums on the finalized current tape and the saved baseline.
  With the same three `class` entries on both sides, the restored subtree
  should still be skipped. Neither repair should modify the caller's snapshot.
- [ ] Review the [Spoonbill upgrade and rollback notes](CHANGELOG.md#renderer-compatibility).
  Spoonbill must switch collision pairs when it adopts this renderer.

## 2. Try to make unequal data compare equal

- [ ] Follow the skip decision in [diffLoop](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala)
  through `regionsEqual`. Equal hashes and lengths still require exact bytes.
  The [collision fixtures](core/shared/src/test/scala/levsha/HashCollisionFixtures.scala)
  include equal-length strings so the length check alone cannot pass the test.
- [ ] Compare the [JVM](core/jvm/src/main/scala/levsha/impl/internal/TapeComparison.scala)
  and [Scala.js](core/js/src/main/scala/levsha/impl/internal/TapeComparison.scala) implementations.
  The JVM must include each slice's array offset. Scala.js must compare the
  final one to three bytes after its word loop. Neither may advance a cursor.
  The [unaligned text test](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala)
  changes each of the last two bytes independently with the hash left intact.
- [ ] In [compareAttrs](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala),
  only two empty lists can skip both lookup passes. Both cursors must consume
  `LAST_ATTR`. For nonempty lists, check first-match handling, removals
  before sets, child positions and [retry after a callback throws](core/shared/src/test/scala/levsha/AttributeDiffTest.scala).

## 3. Check state and serialized output

| Area | What to verify | Regression tests |
| --- | --- | --- |
| [Name validation](core/shared/src/main/scala/levsha/impl/DiffRenderContext.scala) | Validate names before checking state, then cache each kind only after a successful write. The first tag after a swap stays cached. Rejected calls cannot refill the cache after finalization. | [Name reuse and cache lifecycle](core/shared/src/test/scala/levsha/DiffRenderContextRegressionTest.scala) |
| [Positional IDs](core/shared/src/main/scala/levsha/IdBuilder.scala) | A temporary parent lookup preserves the child counter. A real pop clears it. Snapshots own a copy of the active prefix, and reset also clears hidden levels. | [IdBuilderTest](core/shared/src/test/scala/levsha/IdBuilderTest.scala) |
| [XHTML escaping](core/shared/src/main/scala/levsha/impl/XhtmlRenderContext.scala) and [HTML5 closing tags](core/shared/src/main/scala/levsha/impl/Html5RenderContext.scala) | Adjacent escapes, Unicode, empty values and trailing spans survive in text, styles and attributes. Check case-sensitive void tags and custom line breaks. | [XhtmlRenderContextTest](core/shared/src/test/scala/levsha/XhtmlRenderContextTest.scala) |

## 4. Verify the performance claim

Read the [comparison with current main](bench/EXPERIMENTS.md#comparison-with-current-main)
first. The original experiment used an earlier base. Keep the ten existing
workloads separate from the [500-row task list](bench/src/main/scala/levsha/benchmark/TaskListBenchmark.scala).
For each workload divide the base mean time by the candidate mean time, then
take the geometric mean of the ten ratios. Check the individual results too.

The JVM and [Scala.js](bench/node/JsTiming.scala) timings measure the renderer
and counting callbacks. Browser tests cover behavior. Neither measures
end-to-end browser latency. Separate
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
