package avocet

import avocet.Change._
import avocet.DiffRenderContextTest.runDiff
import avocet.HashCollisionFixtures._
import avocet.impl.{DiffRenderContext, OwnedChangesPerformer}
import scala.language.implicitConversions
import utest._

object AttributeDiffTest extends TestSuite {
  private val html = XmlNs.html

  private def element(padding: Int)(body: RenderContext[Nothing] => Unit): Document[Nothing] =
    Document.Node[Nothing] { rc =>
      rc.openNode(html, "div")
      (0 until padding).foreach(i => rc.setAttr(html, s"data-$i", i.toString))
      body(rc)
      rc.closeNode("div")
    }

  val tests = Tests {
    "collisions, reordering and removals preserve callback order and child positions" - {
      assertStillCollide()
      val before = element(16) { rc =>
        rc.setAttr(html, nameA, "gone")
        rc.setAttr(html, nameB, valueA)
        rc.setStyle("width", "20px")
        rc.setAttr(html, "width", "20")
        rc.setAttr(XmlNs.xlink, "href", "x")
        rc.setAttr(html, "href", "y")
        rc.addTextNode("old")
      }
      val after = element(16) { rc =>
        rc.setAttr(html, "href", "y")
        rc.setAttr(html, "width", "30")
        rc.setStyle("height", "50px")
        rc.setAttr(html, nameB, valueB)
        rc.addTextNode("new")
      }
      val changes = runDiff(before, after)
      assert(changes == Seq(
        removeAttr("1", html.uri, nameA),
        removeStyle("1", "width"),
        removeAttr("1", XmlNs.xlink.uri, "href"),
        setAttr("1", "width", html.uri, "30"),
        setStyle("1", "height", "50px"),
        setAttr("1", nameB, html.uri, valueB),
        createText("1_1", "new")))
    }

    "each duplicate is compared with the first baseline value on either side of the threshold" - {
      def duplicate(n: Int, first: String, second: String) = element(n) { rc =>
        rc.setAttr(html, "class", first)
        rc.setAttr(html, "class", second)
      }
      for (n <- Seq(0, 5, 6, 32)) {
        val before = duplicate(n, "a", "b")
        val changes = runDiff(before, duplicate(n, "b", "a"))
        assert(changes == Seq(setAttr("1", "class", html.uri, "b")))
      }
    }

    "large indexed lists can be diffed again after a callback fails" - {
      val rc = DiffRenderContext[Nothing]()
      element(600)(_.setAttr(html, "title", ""))(rc)
      rc.finalizeDocument()
      rc.swap()
      element(600)(_.setAttr(html, "title", "after"))(rc)
      rc.finalizeDocument()
      intercept[IllegalStateException] {
        rc.diff(OwnedChangesPerformer(_ => throw new IllegalStateException("stop")))
      }
      val performer = new DiffTestChangesPerformer
      rc.diff(performer)
      assert(performer.result == Seq(setAttr("1", "title", html.uri, "after")))
    }
  }
}
