package kreuzberg.miniserver

import kreuzberg.*
import kreuzberg.rpc.{Dispatcher, Id}

/**
 * Configuration for MiniServer.
 */
case class MiniServerConfig(
    deployment: DeploymentConfig,
    host: String = "0.0.0.0",
    port: Int = 8090,
    api: Option[Dispatcher[Id]] = None,
    init: Option[InitRequest => String] = None,
    translations: Option[TranslationConfig] = None,
    content: Option[ContentConfig] = None
) {

  /** Warning for content without the translations the pages have. */
  def contentTranslationWarning: Option[String] =
    Option.when(translations.nonEmpty && content.exists(_.translations.isEmpty))(
      "Translations are configured, but ContentConfig.translations is not: content is rendered without translations."
    )
}

case class InitRequest(
    headers: Seq[(String, String)],
    cookies: Seq[(String, String)]
)
