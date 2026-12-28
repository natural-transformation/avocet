package avocet

import avocet.impl.HashBuilder
import java.nio.ByteBuffer
import scala.util.hashing.MurmurHash3
import utest._

object HashBuilderTest extends TestSuite {
  val tests = Tests {
    "byte-oriented callers can still hash attribute and text ranges" - {
      val tape = ByteBuffer.allocate(32)
      val sums = new HashBuilder(1)
      tape.put(1.toByte)
      val start = tape.position()
      sums.open(tape)
      tape.putInt(42).putInt(0) // initial sum and length
      tape.put(0xff.toByte).put(2.toByte)
      val attrsEnd = tape.position()
      sums.hashAttrs(tape)
      val attrs = MurmurHash3.mix(MurmurHash3.mix(42, 255), 2)
      assert(tape.getInt(start) == attrs, tape.position() == attrsEnd)

      tape.put(5.toByte) // delimiter outside the text range
      val textStart = tape.position()
      tape.put(0x80.toByte)
      sums.hashText(tape, textStart)
      assert(tape.getInt(start) == MurmurHash3.mix(attrs, 128), tape.position() == textStart + 1)
    }
  }
}
