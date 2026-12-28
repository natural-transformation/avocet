# Rendering experiments, December 27–28, 2026

## What counts as a 100% improvement?

For a fixed workload, doubling throughput means halving time per operation.
The primary comparison uses **all ten** existing `DiffScenariosBenchmark`
scenarios with their original parameters, including HTML serialization.
The geometric mean of the ten ratios gives each scenario equal weight.
As a second measure, dividing the sum of the old times by the sum of the new
times estimates throughput for a batch containing one operation of each kind.
A real application may have a different mix.

## Comparison with current main

The PR keeps the resizable attribute index from [PR #6](https://github.com/natural-transformation/avocet/pull/6).
Both sides use the benchmark harness from `ccf10c8` with the same task-list
source added. See the [code review guide](../CODE-REVIEW-GUIDE.md) for the
affected paths.

### Same-session comparison, December 28

The earlier comparison used a main baseline measured the previous day.
To reduce the effect of changes in machine load, I ran main (`ccf10c8`),
the PR (`80cd075`), the PR again, then main again on each runtime. The
timed code is identical to `7d3059b`. The two additional tests and the
documentation updates leave the renderer unchanged.

Across the ten scenarios the geometric mean speedup was **2.69× on
the JVM (+169%)** and **1.60× on Scala.js under Node (+60%)**. All
scenarios improved. Eight JVM scenarios more than doubled. The Node
results ranged from 1.26× to 1.91×.

| Scenario | JVM base | JVM PR | JVM gain | Node base | Node PR | Node gain |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| renderOnly | 210.40 | 66.39 | 3.17× | 1,070.45 | 561.86 | 1.91× |
| unchangedTree | 244.45 | 72.70 | 3.36× | 1,459.86 | 862.20 | 1.69× |
| singleTextChange | 258.49 | 90.04 | 2.87× | 1,453.85 | 931.35 | 1.56× |
| singleAttrChange | 260.90 | 84.60 | 3.08× | 1,493.88 | 947.48 | 1.58× |
| deepUnchanged | 19.88 | 7.15 | 2.78× | 108.67 | 69.91 | 1.55× |
| manyAttrsOneChange | 12.17 | 5.37 | 2.27× | 50.98 | 40.51 | 1.26× |
| longNamesUnchanged | 782.09 | 127.14 | 6.15× | 3,255.90 | 1,836.31 | 1.77× |
| collidingValuesAllChange | 166.24 | 109.98 | 1.51× | 1,140.07 | 809.91 | 1.41× |
| growThenShrink | 239.74 | 101.90 | 2.35× | 1,343.17 | 872.10 | 1.54× |
| staticHtml5 | 95.04 | 61.29 | 1.55× | 304.59 | 166.09 | 1.83× |

Times are µs/op. The JVM columns use the mean of ten JMH measurements
per scenario and revision. The Scala.js columns use the median of ten
timed windows under Node 22.21.1 with `fastLinkJS`. Each gain divides the
base time by the PR time. These measurements cover the renderer and
counting callbacks. They exclude browser patching and network latency.
The [paired measurements](paired.csv) preserve all four runs in order.

### After code review, December 28

The cache fix in `7d3059b` measured **2.51× JVM throughput (+151%)** against
the recorded main baseline across the ten scenarios. The ratio of summed
times was 3.05×. Eight scenarios more than doubled. Static HTML improved
1.49× and the all-text collision case improved 1.51×. The separate task
list measured 2.73× for selection changes and 1.83× for serialization.

The [CSV](measurements.csv) records the fixed renderer as `reviewed`.
I ran the same command on the previous draft (`73aec04`, labelled
`pre-review`) immediately afterwards. Both used the same two-fork settings
as December 27. The table shows JMH means and 99.9% confidence intervals.
The speedup column divides the December 27 `base` time by the reviewed time.

| Scenario | Previous draft µs/op | Reviewed µs/op | Speedup vs main |
| --- | ---: | ---: | ---: |
| collidingValuesAllChange | 108.69 ± 3.46 | 108.64 ± 3.59 | 1.51× |
| deepUnchanged | 7.02 ± 0.68 | 8.78 ± 1.06 | 2.07× |
| growThenShrink | 102.05 ± 3.99 | 96.79 ± 19.75 | 2.32× |
| longNamesUnchanged | 128.65 ± 2.65 | 131.65 ± 3.57 | 6.09× |
| manyAttrsOneChange | 5.46 ± 0.24 | 5.75 ± 0.29 | 2.13× |
| renderOnly | 73.31 ± 5.93 | 72.51 ± 5.12 | 2.92× |
| singleAttrChange | 90.10 ± 3.55 | 90.02 ± 4.34 | 2.90× |
| singleTextChange | 130.03 ± 44.49 | 94.44 ± 3.83 | 2.72× |
| staticHtml5 | 62.38 ± 2.00 | 61.96 ± 5.13 | 1.49× |
| unchangedTree | 78.75 ± 12.94 | 77.34 ± 4.64 | 3.08× |
| changeSelection | 66.82 ± 0.90 | 69.61 ± 1.77 | 2.73× |
| serialize | 73.49 ± 2.21 | 78.88 ± 6.68 | 1.83× |

The geometric mean of the ten ratios between the two December 28 runs
was 1.01×. The wide interval on the previous draft's single-text edit
makes that comparison noisy. The deep tree and 64-attribute case took
25% and 5% longer respectively on the fixed renderer in this run.
On a repeat limited to those two scenarios, the deep tree measured
7.56 ± 0.71 µs on the fixed renderer versus 7.10 ± 0.18 µs on the prior
draft. The 64-attribute case measured 5.48 ± 0.41 versus 5.76 ± 0.52 µs.
The intervals overlap in both cases. The CSV keeps these runs separately
as `reviewed-repeat` and `previous-repeat`. They are excluded from the
aggregate.

As a negative control, an isolated checkout kept the old cache ordering,
skipped the last byte in Scala.js and retained a stale finalized subtree
sum during restore. The cache and restore tests failed on both platforms.
The trailing-byte test also failed on Scala.js. All passed on the fixed code.

### Before code review, December 27

The original candidate renderer was `ed6cd36`.

**2.78× JVM throughput (+178%)** by geometric mean across the ten
existing scenarios. The sum of the mean times fell from 2,281.59 µs on
main to 693.34 µs on the PR (3.29× batch throughput). Eight scenarios
more than doubled. Colliding text improved 1.58× and static HTML 1.69×.

Each side ran sequentially with one thread, two forks, three 500 ms
warm-ups and five 500 ms measurements per fork. The tables show JMH means
and 99.9% confidence intervals over ten measurements. B/op is normalized
allocation. The [CSV](measurements.csv) labels these runs `base` and
`candidate`. The diff measurements count callbacks and exclude DOM work.

| Scenario | Main µs/op | PR µs/op | Speedup | Main B/op | PR B/op |
| --- | ---: | ---: | ---: | ---: | ---: |
| collidingValuesAllChange | 163.86 ± 2.41 | 103.70 ± 0.40 | 1.58× | 2.20 | 1.41 |
| deepUnchanged | 18.19 ± 1.54 | 6.70 ± 0.08 | 2.71× | 0.25 | 0.09 |
| growThenShrink | 224.17 ± 20.63 | 97.96 ± 1.38 | 2.29× | 3.05 | 1.33 |
| longNamesUnchanged | 802.25 ± 25.52 | 124.23 ± 1.17 | 6.46× | 26.93 | 1.67 |
| manyAttrsOneChange | 12.24 ± 0.55 | 5.19 ± 0.08 | 2.36× | 0.17 | 0.07 |
| renderOnly | 211.72 ± 3.07 | 64.04 ± 1.00 | 3.31× | 2.92 | 0.87 |
| singleAttrChange | 261.23 ± 6.58 | 80.58 ± 0.84 | 3.24× | 4.94 | 1.09 |
| singleTextChange | 257.21 ± 2.56 | 85.85 ± 1.26 | 3.00× | 4.66 | 1.17 |
| staticHtml5 | 92.62 ± 3.28 | 54.92 ± 6.54 | 1.69× | 395,753.26 | 203,757.76 |
| unchangedTree | 238.10 ± 6.07 | 70.16 ± 0.93 | 3.39× | 4.38 | 0.95 |

The additional 500-row task list exercises the optimized DSL. The two
results below are separate from the aggregate.

| Scenario | Main µs/op | PR µs/op | Speedup | Main B/op | PR B/op |
| --- | ---: | ---: | ---: | ---: | ---: |
| changeSelection | 189.99 ± 1.22 | 66.11 ± 1.68 | 2.87× | 82.57 | 80.89 |
| serialize | 144.73 ± 5.90 | 77.79 ± 6.54 | 1.86× | 824,949.97 | 416,929.06 |

## Original prototype on 9c7a9ca

The remaining experiments document the work before integrating PR #6.
The prototype had a separate 512-bucket attribute index. Its results
include that change, which was dropped when the branch moved to `ccf10c8`.
Use the comparison above to assess the incremental gain of this PR.

**3.31× throughput (+231%)** by geometric mean against the original checkout.
The sum of the mean times fell from 2,420.33 to 713.82 µs for one of each
operation, a **70.5% time reduction** or **3.39× batch throughput**.

| Scenario | Before µs/op | After µs/op | Speedup | Before B/op | After B/op |
| --- | ---: | ---: | ---: | ---: | ---: |
| collidingValuesAllChange | 225.31 ± 36.37 | 107.61 ± 1.77 | 2.09× | 1.54 | 11.50 |
| deepUnchanged | 19.36 ± 0.91 | 6.94 ± 0.09 | 2.79× | 0.13 | 0.05 |
| growThenShrink | 239.80 ± 3.43 | 98.70 ± 1.30 | 2.43× | 1.65 | 13.33 |
| longNamesUnchanged | 725.43 ± 11.19 | 120.57 ± 1.17 | 6.02× | 4.99 | 9.21 |
| manyAttrsOneChange | 27.38 ± 0.41 | 4.12 ± 0.09 | 6.65× | 0.19 | 0.03 |
| renderOnly | 220.48 ± 12.37 | 69.96 ± 5.68 | 3.15× | 1.51 | 0.48 |
| singleAttrChange | 260.26 ± 3.24 | 86.78 ± 7.43 | 3.00× | 1.79 | 13.64 |
| singleTextChange | 316.26 ± 20.32 | 87.99 ± 0.97 | 3.59× | 2.17 | 14.07 |
| staticHtml5 | 142.48 ± 31.89 | 61.07 ± 0.69 | 2.33× | 459,759.33 | 203,760.98 |
| unchangedTree | 243.57 ± 3.65 | 70.09 ± 0.27 | 3.48× | 1.67 | 8.93 |

### Sensitivity to the baseline

Four original timings exceeded the [frozen M2 reference](BASELINE.md#m2-frozen-baseline-2026-11-06)
by over 5%. The most variable were static HTML (fork means of 155, 103 and
169 µs) and colliding text (224, 251 and 201 µs). The table retains all
samples. Comparing the fastest original fork mean to the slowest new fork
mean in each scenario gives a geometric mean of **3.03×**. This sensitivity
check illustrates the effect of variation across JVM forks.

Using the historical M2 timings instead gives **2.97×** by geometric mean
and **3.11×** for one of each. On that reference, eight scenarios more
than doubled. Colliding text improved 1.54× and static HTML 1.53×.

After measuring the new engine, I reran the four outliers on the original
checkout with the same settings except for a single fork (`repeat` in the
CSV). Substituting these times for just those four old measurements gives
**2.99×** overall. The two slowest relative gains are sensitive to the
baseline, so the 2× conclusion applies to the mix.

| Original scenario | Original repeat µs/op | Repeat divided by optimized mean |
| --- | ---: | ---: |
| collidingValuesAllChange | 162.50 | 1.51× |
| renderOnly | 210.75 | 3.01× |
| singleTextChange | 257.21 | 2.92× |
| staticHtml5 | 93.10 | 1.52× |

### Workloads

One operation covers the entire scenario. The wide trees have 2,000 children.
The deep tree has 200 levels. The attribute test changes the selected entry
among 64 attributes. In the sparse-change benchmarks the selected index moves,
so a typical cycle reverts the previous change and makes the next one.
`growThenShrink` includes both cycles. The diff benchmarks count callbacks.
They exclude applying changes to a browser DOM, network transport and user
event handlers.

### Additional template workload on the prototype

The new [task-list benchmark](src/main/scala/levsha/benchmark/TaskListBenchmark.scala)
uses an optimized DSL template with 500 prebuilt tasks, distinct IDs,
quoted text, markup characters and emoji. It changes the selected row and
checks that the first update emits exactly two attribute callbacks. The
serialization benchmark returns the full XHTML string with pretty printing
off. Both used the same three-fork settings on the old and new engines.
These results are separate from the ten-scenario comparison above.

| Scenario | Before µs/op | After µs/op | Speedup | Before B/op | After B/op |
| --- | ---: | ---: | ---: | ---: | ---: |
| changeSelection | 194.35 ± 1.01 | 65.04 ± 1.04 | 2.99× | 81.33 | 80.45 |
| serialize | 150.12 ± 5.06 | 72.19 ± 2.07 | 2.08× | 828,953.04 | 416,928.50 |

## Experiments and decisions

Short JVM runs screened changes before the full comparison. They used the
original JMH harness with the modified classes first on the classpath,
a single fork, three 500 ms warm-ups and three 500 ms measurements. These
trials help spot large gains. Small differences are inconclusive. The
[iteration data](measurements.csv) include these trials as well as the
full runs. All times below are µs/op. Each row names its starting variant.

| Trial | Started from | Change and result | Decision |
| --- | --- | --- | --- |
| `control` | `9c7a9ca` | Short run of the original engine. Render only 213.89, unchanged 245.48, one text change 263.21. | Reference for screening. |
| `word` | control | Mix four bytes per step with `getInt`, then handle trailing bytes. Render only 124.10, unchanged 170.64, one text change 183.13. | Rejected. All three missed 2× and the writer still reread every payload. |
| `fields` | control | Mix the name, namespace, kind and value hashes already available during writing. Render only 76.10, unchanged 107.14. Also tried the attribute index (64 attributes in 6.07) and direct escaping (HTML in 70.50, 203,753 B/op). | Kept field hashing and escaping. Dropped the prototype index after PR #6 landed. |
| `wordsEqual` | fields | Check equality four bytes at a time, then compare the tail. Unchanged 85.49, one text change 106.56. | Kept for Scala.js, which lacks the JDK array range overload. These measurements are on the JVM. |
| `arrays` | fields | Use `Arrays.equals` over the backing array ranges. Unchanged 81.16, one text change 96.97. | Kept on the JVM. No temporary buffers, with slice offsets included. |
| `ids` | arrays | Use an array of shorts with the existing level counter. Render only 71.86, unchanged 79.60. | Kept. Removes duplicate position and limit tracking. |
| `absolute` | ids | Write each UTF-16 unit at an absolute offset and advance the cursor once. Render only 71.33, one text change 93.08 versus 95.44. | Rejected. Little gain on short strings and extra cursor arithmetic. |
| `text` | ids | Consume both text headers once and bypass two empty attribute lists. All texts changing 123.45 versus 121.34. | No measurable speedup in isolation. Kept the simpler forward traversal, which removes the rewind and second decode. |
| `names` | text | Reuse validation for the last immutable name of each kind. Long names 125.92 versus 170.91, render only 65.85 versus 71.90. HTML 67.81 versus 70.50 with direct escaping alone. | Kept for the diff writer. The small HTML gain did not justify retaining names in the serializer. |
| `literals` | fields | Combine adjacent markup literals, match HTML void tags directly and skip empty line breaks. HTML 62.76 versus 70.50. | Kept with a shared line-break helper and the existing case-sensitive tag list. |

## Prototype allocation check

Six engine scenarios reported an increase to roughly 9–14 B/op in JMH.
To distinguish a fixed cost from allocation per node, a separate JVM
probe used `ThreadMXBean.getThreadAllocatedBytes` at 20, 200 and 2,000
children. It compared direct calls to the existing fixture methods followed
by finalize, diff and swap against calling the corresponding benchmark
methods, which pass functions to `cycle`. It checked callback counts on
every iteration. Each combination ran 12,000 warm-up cycles and five
batches of 1,000 measured cycles.

| Workload | Direct B/op at all three sizes | Benchmark method B/op at all three sizes |
| --- | ---: | ---: |
| collidingValuesAllChange | 0 | 16 |
| singleTextChange | 0 | 16 |
| growThenShrink | 0 | 0 |
| longNamesUnchanged | 0 | 0 |

This reproduced a fixed cost in two benchmark wrappers. It did not
reproduce all JMH allocation differences. No measured direct path allocated
in proportion to child count. The new JVM allocation guard exercises the
all-text change at the same three sizes. The full JMH table keeps the
profiler's unadjusted values.

## Correctness and tradeoffs

- Matching hashes still require exact byte equality. The field hashes and
  v2 record layout are unchanged. During restore the validator refreshes
  subtree sums on the private copy, so even unchanged raw documents with
  duplicate attributes take the identical-subtree path. This adds work at
  restore time. The steady-state measurements exclude restoring snapshots.
- The diff writer checks names before checking state, so an invalid name
  still takes precedence. It remembers a name only once its write succeeds.
  Each context holds at most one name per kind (tag, attribute or style), bounded
  to 1,024 UTF-16 units per name. Finalization and reset clear the references.
  Validation reuse requires the same string reference on the JVM.
- The prototype's fixed 2 KiB index could leave long scans when different
  hashes shared a bucket. The final branch keeps the [existing index and
  trimming behavior](../README.md#memory-allocation-model-explanation).
  It skips the lookup only when both attribute lists are empty. Matching
  still includes exact names, namespaces, attribute/style kind and values.
  Removals still precede sets.
- The HTML and XHTML writers emit the same four escape sequences, copying
  runs of unchanged characters directly into the result builder.

The reviewed suite passed on JVM (194), Scala.js (185) and DOM (4), including
the allocation and scaling guards. Each platform's three ScalaCheck
properties ran 100 cases each. Chromium and WebKit passed 50 DOM checks
apiece, and all 16 browser runner checks passed. Added cases cover
equal-length collisions, unaligned tails, a snapshot from the original
commit, duplicate and reordered attributes, performer retry, ID snapshots,
name-validation boundaries and escaped Unicode.

### Timing guards

The [unchanged-tree scaling guard](../core/shared/src/test/scala/levsha/DiffPerformanceGuardTest.scala)
once reported 8.56 against its 3.5 limit on the JVM. It passed twice in
isolation and on a full rerun. The original guard timed seven small batches
followed by seven large ones. Under compiler load, a JIT stall could
affect every sample of just one size.

The first revision alternated 40 times between eight 2,000-child cycles
and one 16,000-child cycle. It compares the fastest times for equal child
counts and keeps the 3.5 limit. It passed 200 runs across four fresh JVMs
while a second thread repeatedly compiled `DiffRenderContext.scala` in
the same JVM. In a separate check, the normal renderer measured 0.96.
An isolated variant that repeated the full subtree comparison once per
4 KiB of matched data (capped at 512 extra passes) measured 6.39 and
failed the guard as intended.

A later review reproduced a false alarm in the attribute guard. All six
guards now use [`timeMinPair`](../core/shared/src/test/scala/levsha/PerfFixtures.scala)
to alternate the two workloads for 40 rounds and retain each side's
fastest time. All ratio limits are unchanged. Four fresh JVMs each ran
the full set 50 times while another thread in the same JVM repeatedly
compiled `DiffRenderContext.scala`. All 1,200 guard executions passed.

The wide-tree edit guard used to repeat the warm-up edit, so every timed
diff skipped an identical tree. It now moves the edit once per pair and
uses the same input for render-only and render-plus-diff. Each timed diff
must emit two callbacks, one to undo the previous edit and one to apply
the new edit. The final return to the plain tree must emit one.

In an isolated JVM check, repeating each equal non-root subtree comparison
256 extra times left the root skip fast. The old guard missed this fault
in all five trials. The new guard caught it in all three trials, with
cycle-to-render ratios of 32.52–34.69 against the limit of 4. Healthy
controls passed in both versions.

### Snapshot and compatibility checks

The mixed snapshot test compares every byte after restoring both tapes.
In isolated JVM runs it caught five individual faults. Those were
omitting text hashes in either the writer or the reader, or ignoring
the style flag, attribute namespace or tag namespace in the reader.
Each fault failed only that test in the 47-test regression suite.

I ran Spoonbill's `RendererCollisionWitnesses.requireStillCollide()` from
`68802a1b` against both engines. Avocet 2.0.2 accepted the old pair and
rejected the replacement. The PR accepted the replacement and rejected
the old pair. This checked the startup condition only. In a separate
rollback test, 2.0.2 restored a PR snapshot containing the same key three
times with values `a`, `b`, `a`. Its first diff emitted a set to `b` for
an unchanged tree, for both attributes and styles. The single-key control
emitted nothing. See the [migration notes](../CHANGELOG.md#renderer-compatibility).

## Reproduction

All runs used the repository flake (nixpkgs `c0b0e0fddf73fd517c3471e546c0df87a42d53f4`),
Apple M4 Max, 128 GiB, Darwin 27.2.0 arm64, Azul JDK 21.0.8, Scala 3.3.7,
sbt 1.10.7 and JMH 1.37.

### Same-session runs

Use the matched JMH command below with `-f 1` and only
`.*DiffScenariosBenchmark.*`. Run each checkout twice in the order
above with separate result files. The recorded runs invoked JMH directly
on the compiled benchmark classpaths. Each row of `paired.csv` holds
the five post-warm-up measurements for one scenario in one run.

For Scala.js, the [timing driver](node/JsTiming.scala) uses the same
scenario bodies with JMH annotations and imports stripped in temporary
copies. It primes each method once, warms up for 250 ms, then measures
five windows of at least 100 ms. It checks the sum of the return values
outside each window. Run from the repository root with both commits available.

```sh
d=$(mktemp -d)
for rev in ccf10c8 80cd075; do
  mkdir "$d/$rev"
  git archive "$rev" | tar -xf - -C "$d/$rev"
  src="$d/$rev/core/js/src/main/scala"
  mkdir -p "$src"
  cp bench/node/JsTiming.scala "$src/"
  sed -E '/^import org.openjdk.jmh.annotations/d; /^import java.util.concurrent.TimeUnit/d; s/@Benchmark def /def /; /^[[:space:]]*@/d' \
    "$d/$rev/bench/src/main/scala/levsha/benchmark/DiffScenariosBenchmark.scala" > "$src/DiffScenariosBenchmark.scala"
  (cd "$d/$rev" && nix develop . --no-write-lock-file --command sbt coreJS/fastLinkJS)
  cp "$d/$rev"/core/js/target/scala-3.3.7/*-fastopt/main.js "$d/$rev.js"
  printf '\nrunTiming();\n' >> "$d/$rev.js"
done
for rev in ccf10c8 80cd075 80cd075 ccf10c8; do
  echo "$rev"
  nix develop . --no-write-lock-file --command node "$d/$rev.js"
done
```

Each output row gives the scenario, window number, operation count,
elapsed milliseconds and checksum. Multiply milliseconds by 1,000 and
divide by the operation count for µs/op.

To recompute the two same-session results from the repository root, run

```sh
python3 - <<'PY'
import csv
from collections import defaultdict
from statistics import geometric_mean, mean, median

samples = defaultdict(list)
with open("bench/paired.csv") as f:
    for runtime, run, commit, scenario, *times in list(csv.reader(f))[1:]:
        samples[runtime, commit, scenario].extend(map(float, times))
for runtime, center in [("JVM", mean), ("Node", median)]:
    names = {name for env, _, name in samples if env == runtime}
    assert len(names) == 10
    print(runtime, geometric_mean(
        center(samples[runtime, "ccf10c8", k]) / center(samples[runtime, "80cd075", k])
        for k in names))
PY
```

### Matched PR comparison

Use separate checkouts of `ccf10c8` and the PR head. Copy only
[`TaskListBenchmark.scala`](src/main/scala/levsha/benchmark/TaskListBenchmark.scala)
into the same directory on the base. Run sequentially, changing `base.json`
to `reviewed.json` in the second checkout.

```sh
nix develop . --no-write-lock-file --command sbt \
  'bench/Jmh/run -wi 3 -i 5 -f 2 -w 500ms -r 500ms -prof gc -rf json -rff base.json .*DiffScenariosBenchmark.* .*TaskListBenchmark.*'
```

### Original experiment settings

The original reference run used a clean local clone of `9c7a9ca`.
Each full run used one thread, three fresh JVMs
per scenario, five 1 s warm-ups and five 1 s measurements per JVM. JMH
reports the mean and its 99.9% confidence interval over the 15 measurements.
B/op is the GC profiler's normalized allocation, distinct from retained memory.

The prototype used the following commands. Its fixed-size index was an
experimental implementation and is absent from the final branch. The CSV
pairs `before` with `after` for the ten scenarios and `tasks-before` with
`tasks-after` for the additional template.

```sh
nix develop . --no-write-lock-file --command sbt \
  'bench/Jmh/run -wi 5 -i 5 -f 3 -w 1 -r 1 -prof gc -rf json -rff results.json .*DiffScenariosBenchmark.*' \
  'bench/Jmh/run -wi 5 -i 5 -f 3 -w 1 -r 1 -prof gc -rf json -rff tasks.json .*TaskListBenchmark.*'
nix develop . --no-write-lock-file --command sbt +test domFixture/fastLinkJS bench/compile
nix develop .#browser --no-write-lock-file --command bash scripts/test-dom-fixture.sh
```

### Recalculate the earlier cross-day comparison

The CSV preserves the measured times and normalized allocations from JMH's
JSON `rawData`, rounded to six decimal places, with warm-ups excluded.
To recalculate the 2.51× comparison from the repository root, run

```sh
python3 - <<'PY'
import csv
from collections import defaultdict
from statistics import geometric_mean, mean

runs = {"base": defaultdict(list), "reviewed": defaultdict(list)}
with open("bench/measurements.csv") as f:
    for row in csv.DictReader(f):
        if row["run"] in runs and row["benchmark"] not in {"changeSelection", "serialize"}:
            runs[row["run"]][row["benchmark"]].append(float(row["us_per_op"]))
before, after = runs["base"], runs["reviewed"]
assert before.keys() == after.keys() and len(before) == 10
assert all(len(samples) == 10 for run in runs.values() for samples in run.values())
print("Geometric mean", geometric_mean(mean(before[k]) / mean(after[k]) for k in before))
print("One of each", sum(map(mean, before.values())) / sum(map(mean, after.values())))
PY
```

In this linked Git worktree sbt-git's JGit reader failed at startup with
`NoWorkTreeException`. A temporary local `.sbt` file containing
`com.github.sbt.git.SbtGit.useReadableConsoleGit` let sbt read Git metadata.
The benchmark code and JVM options were unchanged. A first test compile
also caught a Scala implicit conversion in the new snapshot fixture. It now
decodes hex pairs explicitly.
