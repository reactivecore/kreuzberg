package kreuzberg.extras

import kreuzberg.extras
import kreuzberg.extras.Error.ValidationError
import kreuzberg.extras.Result
import kreuzberg.i18n.{MessageFormat, Translations}

/** Simple validators */
trait Validator[-T] {

  /** Validate some value, returns list of violations. */
  def validate(value: T): Option[ValidationError]

  def validated[U <: T](value: U): Result[?] = validate(value).toLeft(())

  /** Chains multiple validators. */
  def chain[U <: T](other: Validator[U]): Validator[U] = {
    other match {
      case Validator.succeed => this
      case _                 => { in =>
        extras.Error.ValidationError.combineOpt(this.validate(in), other.validate(in))
      }
    }
  }

  /** Contramaps */
  def contraMap[U](f: U => T): Validator[U] = { in =>
    validate(f(in))
  }
}

object Validator {

  case object succeed extends Validator[Any] {
    override def validate(value: Any): Option[ValidationError] = None

    override def chain[U <: Any](other: Validator[U]): Validator[U] = other
  }

  /** Fails with `msg` where `f` is false. The message is evaluated on each violation, so it may call `tr`. */
  def fromPredicate[T](f: T => Boolean, msg: => String): Validator[T] = input => {
    if (f(input)) {
      None
    } else {
      Some(extras.Error.SingleValidationError(msg))
    }
  }

  def fromFunction[T](f: T => Option[ValidationError]): Validator[T] = (value: T) => f(value)

  /** Message translated by the key `kreuzberg.validator.minLength` (`%1`: the length), if the catalogs contain it. */
  def minLength(length: Int): Validator[String] =
    fromPredicate(
      _.length >= length,
      builtInMessage("kreuzberg.validator.minLength", "Length must be at least %1 characters", length)
    )

  /** Message translated by the key `kreuzberg.validator.email`, if the catalogs contain it. */
  def email: Validator[String] =
    fromPredicate(s => emailRegex.matches(s), builtInMessage("kreuzberg.validator.email", "Not a valid Email address"))

  /** The current translation of `key`, otherwise the English `fallback`. */
  private def builtInMessage(key: String, fallback: String, args: Any*): String =
    MessageFormat.format(Translations.current.lookup(key).getOrElse(fallback), args)

  private val emailRegex =
    """^[a-zA-Z0-9\.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$""".r
}
