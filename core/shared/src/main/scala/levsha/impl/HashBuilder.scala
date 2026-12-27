package avocet.impl

import java.nio.ByteBuffer
import avocet.RenderException
import scala.util.hashing.MurmurHash3

/**
  * Maintains the content hash (`sum`) and the length field of every open node
  * while a document is written to the tape.
  *
  * The length is stored relative to the node's `sum` field, so two equal
  * subtrees have byte-identical encodings wherever they sit in the buffer.
  */
class HashBuilder(private val posStack: Stack = new Stack(),
                  private var lastOpenPos: Int = 0) {

  /** Builds a hash stack able to hold `capacity` nested open nodes. */
  def this(capacity: Int) = this(new Stack(new Array[Int](capacity)), 0)

  def open(target: ByteBuffer): Unit = {
    val pos = target.position()
    posStack.push(pos)
    lastOpenPos = pos + 8
  }

  // Keep the byte-oriented API for existing callers. The tape writer uses
  // mix instead, as it already has the hashes of every name and value.
  def hashAttrs(target: ByteBuffer): Unit = hashText(target, lastOpenPos)

  def hashText(target: ByteBuffer, textStart: Int): Unit = if (posStack.nonEmpty) {
    val nodeStart = posStack.peek
    val textEnd = target.position()
    var i = textStart
    var hash = target.getInt(nodeStart)
    while (i < textEnd) {
      hash = MurmurHash3.mix(hash, target.get(i) & 0xFF)
      i = i + 1
    }
    target.putInt(nodeStart, hash)
  }

  /** Fold a field or completed child into its enclosing element, if any. */
  private[impl] def mix(target: ByteBuffer, hash: Int): Unit = if (posStack.nonEmpty) {
    val parent = posStack.peek
    target.putInt(parent, MurmurHash3.mix(target.getInt(parent), hash))
  }

  def close(target: ByteBuffer): Unit = {
    val nodeStartPos = posStack.pop()
    val nodeEndPos = target.position()
    val size = nodeEndPos - lastOpenPos
    val hash = MurmurHash3.finalizeHash(target.getInt(nodeStartPos), size)
    target.putInt(nodeStartPos, hash)
    // Length of the node relative to its `sum` field (position independent)
    target.putInt(nodeStartPos + 4, nodeEndPos - nodeStartPos)
    mix(target, hash)
  }

  /** Number of currently open nodes. */
  def depth: Int = posStack.size

  def nonEmpty: Boolean = posStack.nonEmpty

  /** Forgets every open node. Used when a partially written document is discarded. */
  def clear(): Unit = {
    posStack.clear()
    lastOpenPos = 0
  }
}

private[impl] class Stack(val array: Array[Int] = new Array(256),
                    var i: Int = 0) {
  def push(v: Int): Unit = {
    if (i >= array.length)
      throw RenderException.limit(s"nesting depth exceeds ${array.length}")
    array(i) = v
    i = i + 1
  }

  def pop(): Int = {
    if (i <= 0)
      throw RenderException.invalidState("closeNode without a matching openNode")
    i = i - 1
    array(i)
  }

  def peek: Int =
    array(i - 1)

  def nonEmpty: Boolean =
    i > 0

  def size: Int = i

  def clear(): Unit =
    i = 0
}
/*
ul(0
  li(a), 10
  li(b), 20
  li(c), 30
  li(d), 40
)
*/
