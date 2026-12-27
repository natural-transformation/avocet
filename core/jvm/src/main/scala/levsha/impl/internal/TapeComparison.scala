package avocet.impl.internal

import java.nio.ByteBuffer
import java.util.Arrays

private[impl] object TapeComparison {
  /** Both tapes are heap slices. Include each slice's base when comparing the backing arrays. */
  def equal(a: ByteBuffer, aOffset: Int, b: ByteBuffer, bOffset: Int, length: Int): Boolean = {
    val startA = a.arrayOffset() + aOffset
    val startB = b.arrayOffset() + bOffset
    Arrays.equals(a.array(), startA, startA + length, b.array(), startB, startB + length)
  }
}
