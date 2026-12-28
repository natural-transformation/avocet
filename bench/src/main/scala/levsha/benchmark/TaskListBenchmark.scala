package avocet.benchmark

import avocet.benchmark.DiffScenariosBenchmark.CountingPerformer
import avocet.dsl._
import avocet.dsl.html._
import avocet.impl.{DiffRenderContext, TextPrettyPrintingConfig}
import avocet.text.renderHtml
import org.openjdk.jmh.annotations._

import java.util.concurrent.TimeUnit

/** Supplement the raw interpreter benchmarks with an optimized template.
  * Prepare the application data once so rendering includes iteration and
  * escaping but excludes creating the task list.
  */
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
class TaskListBenchmark {
  private case class Task(index: Int, id: String, label: String)
  private val rows = Vector.tabulate(500)(i => Task(i, s"task-$i", s"""Review "$i" & update <notes> 📝"""))
  private var selected = 0
  private val template = optimize {
    ul(clazz := "tasks", each(rows) { row =>
      li(id := row.id, clazz := (if (row.index == selected) "selected" else "task"),
        span(row.label), button("Edit"))
    })
  }
  private val context = DiffRenderContext[Nothing]()
  private val performer = new CountingPerformer

  @Setup(Level.Trial)
  def setup(): Unit = {
    template(context)
    context.finalizeDocument()
    context.swap()
    require(changeSelection() == 2)
  }

  @Benchmark def changeSelection(): Int = {
    selected = (selected + 1) % rows.length
    performer.count = 0
    template(context)
    context.finalizeDocument()
    context.diff(performer)
    context.swap()
    performer.count
  }

  @Benchmark def serialize(): String =
    renderHtml(template, TextPrettyPrintingConfig.noPrettyPrinting)
}
