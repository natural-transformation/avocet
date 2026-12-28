package avocet.benchmark

import scala.scalajs.js

object JsTiming {
  private def clock(): Double = js.Dynamic.global.performance.now().asInstanceOf[Double]

  private def sample(name: String, expected: Int, batch: Int = 1)(fn: (DiffScenariosBenchmark, AttributeChangeState) => Int): Unit = {
    val bench = new DiffScenariosBenchmark
    bench.nodes = 2000
    bench.setup()
    val attrs = new AttributeChangeState
    attrs.attributes = 64
    attrs.setup()
    // First call can have a different count, e.g. one change before edits rotate.
    fn(bench, attrs)
    var round = 0
    while (round <= 5) {
      val duration = if (round == 0) 250.0 else 100.0
      var ops = 0
      var checksum = 0
      val start = clock()
      var elapsed = 0.0
      while (elapsed < duration) {
        var i = 0
        while (i < batch) {
          checksum += fn(bench, attrs)
          i += 1
        }
        ops += batch
        elapsed = clock() - start
      }
      require(checksum == ops * expected, s"$name returned $checksum over $ops cycles, expected ${ops * expected}")
      if (round > 0) println(s"$name,$round,$ops,$elapsed,$checksum")
      round += 1
    }
  }

  @scala.scalajs.js.annotation.JSExportTopLevel("runTiming")
  def runTiming(): Unit = {
    sample("renderOnly", 2000)((b, _) => b.renderOnly())
    sample("unchangedTree", 0)((b, _) => b.unchangedTree())
    sample("singleTextChange", 2)((b, _) => b.singleTextChange())
    sample("singleAttrChange", 2)((b, _) => b.singleAttrChange())
    sample("deepUnchanged", 0, 8)((b, _) => b.deepUnchanged())
    sample("manyAttrsOneChange", 2, 8)((b, a) => b.manyAttrsOneChange(a))
    sample("longNamesUnchanged", 0)((b, _) => b.longNamesUnchanged())
    sample("collidingValuesAllChange", 2000)((b, _) => b.collidingValuesAllChange())
    sample("growThenShrink", 1980)((b, _) => b.growThenShrink())
    sample("staticHtml5", 56011)((b, _) => b.staticHtml5())
  }
}
