package kreuzberg.extras

import kreuzberg.extras.Error.SingleValidationError
import kreuzberg.i18n.Translations
import kreuzberg.testcore.TestBase

class ValidatorTest extends TestBase {

  private val german = Translations.fromMap(
    "de",
    Nil,
    Map(
      "kreuzberg.validator.email"     -> "Keine gültige E-Mail-Adresse",
      "kreuzberg.validator.minLength" -> "Mindestens %1 Zeichen",
      "positive"                      -> "Muss positiv sein"
    )
  )

  "fromPredicate" should "evaluate the message on each violation" in {
    val positive =
      Validator.fromPredicate[Int](_ > 0, Translations.current.lookup("positive").getOrElse("Must be positive"))
    positive.validate(1) shouldBe None
    positive.validate(0) shouldBe Some(SingleValidationError("Must be positive"))
    Translations.withCurrent(german)(positive.validate(0)) shouldBe Some(SingleValidationError("Muss positiv sein"))
  }

  "built-in validators" should "use translated messages, falling back to English" in {
    Validator.email.validate("nope") shouldBe Some(SingleValidationError("Not a valid Email address"))
    Validator.minLength(3).validate("ab") shouldBe Some(SingleValidationError("Length must be at least 3 characters"))
    Translations.withCurrent(german) {
      Validator.email.validate("nope") shouldBe Some(SingleValidationError("Keine gültige E-Mail-Adresse"))
      Validator.minLength(3).validate("ab") shouldBe Some(SingleValidationError("Mindestens 3 Zeichen"))
      Validator.email.validate("a@example.com") shouldBe None
    }
  }
}
