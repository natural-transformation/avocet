package avocet.impl.internal

import java.nio.ByteBuffer

private[impl] object TapeComparison {
  /** Scala.js lacks the range overload of Arrays.equals. Both slices have native byte order. */
  def equal(a: ByteBuffer, aOffset: Int, b: ByteBuffer, bOffset: Int, length: Int): Boolean = {
    var i = 0
    while (i <= length - 4) {
      if (a.getInt(aOffset + i) != b.getInt(bOffset + i)) return false
      i += 4
    }
    while (i < length) {
      if (a.get(aOffset + i) != b.get(bOffset + i)) return false
      i += 1
    }
    true
  }
}
