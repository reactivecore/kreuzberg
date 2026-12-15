package kreuzberg

import org.scalajs.dom.{CustomEvent, Event}

/**
 * Route links: plain HTML links with a `data-route` attribute, e.g. in Markdown `[Laterna](/laterna){data-route}`.
 *
 * Both engines turn a click on such a link into a [[EventName]] DOM event, which bubbles up from the link to the window
 * and carries the path (with query and fragment) as `detail`. If a listener prevents its default (the router does), the
 * browser doesn't follow the link. Otherwise, e.g. without router, the link works as a normal link.
 *
 * Clicks are left to the browser, if
 *   - a modifier key or another than the primary button is used (e.g. "open in new tab"),
 *   - the link has a `target` (other than `_self`) or a `download` attribute,
 *   - the link points to another origin,
 *   - or only the fragment differs from the current location (the browser scrolls to the anchor).
 */
object RouteLink {

  /** Attribute marking route links. */
  val Attribute: String = "data-route"

  /** Name of the DOM event, dispatched on the clicked link. */
  val EventName: String = "krz-route"

  /** Route link clicks anywhere in the page; the default (following the link) is prevented. */
  val navigations: EventSource[String] = EventSource
    .Js(JsEvent(None, EventName, preventDefault = true))
    .collect(Function.unlift(path))

  /** Path (with query and fragment) of a route link event. */
  def path(event: Event): Option[String] = event match {
    case c: CustomEvent if c.`type` == EventName =>
      c.detail match {
        case s: String if s.startsWith("/") => Some(s)
        case _                              => None
      }
    case _                                       => None
  }
}
