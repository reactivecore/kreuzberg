package kreuzberg.i18n

import kreuzberg.Logger

/** Messages of the active locale. */
trait Translations {

  /** Effective locale (e.g. `de`). */
  def locale: String

  /** Locales the server offers. */
  def available: Seq[String]

  /** Looks up the raw message. */
  def lookup(key: String): Option[String]

  /** Looks up and formats a message. A missing key yields the key itself. */
  final def format(key: String, args: Seq[Any]): String = {
    lookupOrMissing(key).fold(identity, MessageFormat.format(_, args))
  }

  /** Like [[format]], but formats `fallback` for a missing key. */
  final def formatOrElse(key: String, fallback: String, args: Seq[Any]): String = {
    MessageFormat.format(lookup(key).getOrElse(fallback), args)
  }

  /** Looks up the raw message; a missing key is logged and returned as `Left`. */
  final def lookupOrMissing(key: String): Either[String, String] = {
    lookup(key).toRight {
      Logger.debug(s"Missing translation for ${key} in locale ${locale}")
      key
    }
  }
}

object Translations {

  /**
   * Translations of the current page. In the browser, they are delivered by the MiniServer upon page load. On the JVM,
   * a server-side engine provides them per request (see `TranslationsPlatform.withBackend`), or [[withCurrent]] sets
   * them; otherwise they are empty, so `tr` returns the key.
   */
  def current: Translations = TranslationsPlatform.current

  /**
   * Runs `f` with `translations` as [[current]] on the current thread, e.g. for one request of a server, an email or a
   * background job. Work that continues on another thread (e.g. `Future` callbacks) does not see them.
   */
  def withCurrent[T](translations: Translations)(f: => T): T = TranslationsPlatform.withCurrent(translations)(f)

  /** Switches the locale (by Cookie) and reloads the page. No-op outside the browser and server-side engines. */
  def switchLocale(locale: String): Unit = TranslationsPlatform.switchLocale(locale)

  /** Translations backed by a Scala map. */
  def fromMap(locale: String, available: Seq[String], entries: Map[String, String]): Translations = {
    MapTranslations(locale, available, entries)
  }

  /** Locale name of the default (schema) catalog. */
  val DefaultLocale = "default"

  /** No translations, every key resolves to itself. */
  val empty: Translations = fromMap(DefaultLocale, Nil, Map.empty)

  /** Name of the global variable the MiniServer injects. */
  val GlobalName = "kreuzbergTranslations"

  /** Prefix of the keys Kreuzberg itself looks up (e.g. `kreuzberg.validator.email`). */
  val BuiltInKeyPrefix = "kreuzberg."

  /** Default name of the cookie storing the selected locale. */
  val DefaultCookieName = "lang"

  private case class MapTranslations(locale: String, available: Seq[String], entries: Map[String, String])
      extends Translations {
    override def lookup(key: String): Option[String] = entries.get(key)
  }
}
