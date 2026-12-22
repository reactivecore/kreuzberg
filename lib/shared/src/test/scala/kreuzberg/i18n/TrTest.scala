package kreuzberg.i18n

import kreuzberg.testcore.TestBase

class TrTest extends TestBase {

  it should "return the key without translations" in {
    tr("some.key") shouldBe "some.key"
    tr("some.key", 1, 2) shouldBe "some.key"
  }

  it should "use the translations set with withCurrent, nested and only within" in {
    val de = Translations.fromMap("de", Seq("en", "de"), Map("greeting" -> "Hallo %1"))
    val fr = Translations.fromMap("fr", Seq("en", "fr"), Map("greeting" -> "Salut %1"))
    Translations.withCurrent(de) {
      tr("greeting", "Alice") shouldBe "Hallo Alice"
      Translations.withCurrent(fr)(tr("greeting", "Bob")) shouldBe "Salut Bob"
      Translations.current.locale shouldBe "de"
    }
    tr("greeting") shouldBe "greeting"
  }

  it should "restore the translations when the block throws" in {
    val de = Translations.fromMap("de", Seq("en", "de"), Map("greeting" -> "Hallo"))
    an[IllegalStateException] should be thrownBy Translations.withCurrent(de)(throw IllegalStateException("boom"))
    tr("greeting") shouldBe "greeting"
  }

  it should "not compile with a non literal key" in {
    assertDoesNotCompile("""val k = "x"; tr(k)""")
  }
}
