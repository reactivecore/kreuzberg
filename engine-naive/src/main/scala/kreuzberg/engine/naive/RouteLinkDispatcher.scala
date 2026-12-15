package kreuzberg.engine.naive

import kreuzberg.RouteLink
import org.scalajs.dom
import org.scalajs.dom.{CustomEvent, CustomEventInit, Element, HTMLAnchorElement, MouseEvent}

/**
 * Turns clicks on route links inside the root element into [[RouteLink.EventName]] events, see [[RouteLink]]. The
 * server-side engine does the same in `kreuzberg-client.js`.
 */
private[naive] object RouteLinkDispatcher {

  def install(root: Element): Unit = {
    // Bubbling: listeners of the link's components may prevent the default first
    root.addEventListener("click", (e: MouseEvent) => onClick(e))
  }

  private def onClick(e: MouseEvent): Unit = {
    val plainClick = !e.defaultPrevented && e.button == 0 && !(e.altKey || e.ctrlKey || e.shiftKey || e.metaKey)
    val link       = e.target match {
      case target: Element if plainClick => Option(target.closest(s"a[${RouteLink.Attribute}]"))
      case _                             => None
    }
    for {
      l    <- link
      path <- routePath(l.asInstanceOf[HTMLAnchorElement])
    } {
      val init = new CustomEventInit {}
      init.bubbles = true
      init.cancelable = true
      init.detail = path
      // false: a listener (the router) prevented the default
      if (!l.dispatchEvent(new CustomEvent(RouteLink.EventName, init))) {
        e.preventDefault()
      }
    }
  }

  /** Path of a link, if it is followed by the router. */
  private def routePath(link: HTMLAnchorElement): Option[String] = {
    val location   = dom.window.location
    val url        = new dom.URL(link.href)
    val ownWindow  = link.target.isEmpty || link.target == "_self"
    val anchorOnly = url.hash.nonEmpty && url.pathname == location.pathname && url.search == location.search
    Option.when(ownWindow && !link.hasAttribute("download") && url.origin == location.origin && !anchorOnly) {
      url.pathname + url.search + url.hash
    }
  }
}
