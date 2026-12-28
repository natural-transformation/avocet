package avocet

import avocet.impl.internal.Hashing

/**
  * Fixed inputs whose hashes collide under the engine's hash functions.
  * Tests assert the fixture still collides before relying on it, so a
  * change of hash function cannot silently turn a collision test into an
  * ordinary one. No test searches for collisions at run time.
  */
object HashCollisionFixtures {

  /** Tag/attribute/style names with equal `Hashing.nameHash` (String.hashCode). */
  val nameA = "Aa"
  val nameB = "BB"

  /** Text/value strings with equal `Hashing.valueHash` (MurmurHash3). Found by the plan review. */
  val valueA = "t86388"
  val valueB = "t118091"

  /** Equal-length texts with the same value hash, hence also the same
    * subtree sum in `div(text)`. Length cannot short-circuit either check.
    */
  val subtreeTextA = "item-117924"
  val subtreeTextB = "item-195983"

  def assertStillCollide(): Unit = {
    assert(nameA != nameB && Hashing.nameHash(nameA) == Hashing.nameHash(nameB),
      "name collision fixture no longer collides")
    assert(valueA != valueB && Hashing.valueHash(valueA) == Hashing.valueHash(valueB),
      "value collision fixture no longer collides")
    assert(subtreeTextA != subtreeTextB && subtreeTextA.length == subtreeTextB.length &&
      Hashing.valueHash(subtreeTextA) == Hashing.valueHash(subtreeTextB),
      "equal-length value collision fixture no longer collides")
  }
}
