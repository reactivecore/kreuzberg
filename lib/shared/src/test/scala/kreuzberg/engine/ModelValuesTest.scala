package kreuzberg.engine

import kreuzberg.Model
import kreuzberg.testcore.TestBase

class ModelValuesTest extends TestBase {

  it should "keep values of subscribed and retained models" in {
    val subscribed = Model.create(0)
    val dropped    = Model.create(0)
    val retained   = Model.createRetained(0)
    val values     = ModelValues()
      .withModelValue(subscribed, 1)
      .withModelValue(dropped, 2)
      .withModelValue(retained, 3)
      .collectGarbage(Set(subscribed.id))
    values.value(subscribed) shouldBe 1
    values.value(dropped) shouldBe 0
    values.value(retained) shouldBe 3
  }
}
