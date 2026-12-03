package avocet.impl.internal

import java.nio.ByteBuffer
import java.util.Arrays
import scala.annotation.tailrec

/** Points each name hash at its first attribute record. The caller still
  * compares the namespace, role and name bytes starting at that position.
  */
private[impl] final class AttrIndex {
  private final val MinEntries = 8
  private var offsets = Array.emptyIntArray
  private var mask = 0
  private var start = 0
  private var end = 0
  private var lookupsBeforeBuild = 0

  def retainedBytes: Long = offsets.length.toLong * 4

  def reset(first: Int): Unit = {
    start = first
    mask = 0
    lookupsBeforeBuild = MinEntries
  }

  // The opcode and namespace precede the four-byte hash and two-byte name length.
  private def nameHash(tape: ByteBuffer, pos: Int): Int = tape.getInt(pos + 2)

  private def next(tape: ByteBuffer, pos: Int): Int = {
    val nameLength = tape.getShort(pos + 6) & 0xffff
    val valueStart = pos + Op.OpAttrSize + nameLength
    valueStart + tape.getInt(valueStart - 4)
  }

  // An attribute always follows an OPEN record, so zero is a free slot.
  private def slot(tape: ByteBuffer, hash: Int): Int = {
    @tailrec def probe(i: Int): Int = {
      val record = offsets(i)
      if (record == 0 || tape.getInt(record + 2) == hash) i
      else probe((i + 1) & mask)
    }
    probe((hash ^ (hash >>> 16)) & mask)
  }

  private def build(tape: ByteBuffer): Unit = {
    @tailrec def count(pos: Int, entries: Int): Int =
      if (tape.get(pos) == Op.OpAttr) count(next(tape, pos), entries + 1)
      else {
        end = pos // LAST_ATTR terminates an unsuccessful search.
        entries
      }

    @tailrec def insert(pos: Int): Unit =
      if (pos < end) {
        val i = slot(tape, nameHash(tape, pos))
        if (offsets(i) == 0) offsets(i) = pos
        insert(next(tape, pos))
      }

    val entries = count(start, 0)
    if (entries >= MinEntries) {
      val size = Integer.highestOneBit(entries - 1) * 4
      if (offsets.length < size) offsets = new Array[Int](size)
      else Arrays.fill(offsets, 0, size, 0)
      mask = size - 1
      insert(start)
    }
  }

  /** The query tape is positioned at the opcode following the current attribute. */
  def firstPossible(tape: ByteBuffer, hash: Int, queries: ByteBuffer): Int = {
    if (lookupsBeforeBuild > 0) {
      lookupsBeforeBuild -= 1
      if (lookupsBeforeBuild == 0 && queries.get(queries.position()) == Op.OpAttr) build(tape)
    }
    if (mask == 0) start
    else {
      val pos = offsets(slot(tape, hash))
      if (pos == 0) end else pos
    }
  }

  // Even the shortest attribute record uses more bytes than its share of the
  // table. Release an oversized index even when the tape is at its size floor.
  def trim(baselineBytes: Long): Unit =
    if (retainedBytes > baselineBytes) offsets = Array.emptyIntArray
}
