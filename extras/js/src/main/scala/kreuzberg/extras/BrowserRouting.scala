package kreuzberg.extras

import org.scalajs.dom.{MutationObserver, MutationObserverInit}

object BrowserRouting {
  def getCurrentResource(): UrlResource = {
    val pathname = org.scalajs.dom.window.location.pathname
    val search   = org.scalajs.dom.window.location.search
    val fragment = org.scalajs.dom.window.location.hash
    UrlResource(pathname + search + fragment)
  }

  def setDocumentTitle(title: String): Unit = {
    org.scalajs.dom.document.title = title
  }

  def pushState(title: String, target: String): Unit = {
    org.scalajs.dom.window.history.pushState((), title, target)
    // Unlike following a link, pushState doesn't scroll
    scrollToFragment()
  }

  def replaceState(title: String, target: String): Unit = {
    org.scalajs.dom.window.history.replaceState((), title, target)
  }

  /**
   * Scroll to the element of the location's fragment, as soon as it is rendered (e.g. in the engine's next iteration,
   * or later by lazy routes). Same as `scrollToFragment` of `kreuzberg-client.js`.
   */
  private def scrollToFragment(): Unit = {
    val window = org.scalajs.dom.window
    val hash   = window.location.hash
    val id     = UrlResource(hash).fragment

    // True when done: scrolled, or the location changed meanwhile
    def tryScroll(): Boolean = {
      window.location.hash != hash || {
        val element = Option(org.scalajs.dom.document.getElementById(id))
        element.foreach(_.scrollIntoView())
        element.nonEmpty
      }
    }

    if (id.nonEmpty) {
      // After the engine's next iteration (already scheduled), which renders the new page
      scalajs.js.timers.setTimeout(0) {
        if (!tryScroll()) {
          val observer = new MutationObserver((_, observer) => if (tryScroll()) observer.disconnect())
          val init     = new MutationObserverInit {}
          init.childList = true
          init.subtree = true
          observer.observe(org.scalajs.dom.document.body, init)
          scalajs.js.timers.setTimeout(MaxScrollWaitMillis)(observer.disconnect())
        }
      }
    }
  }

  private val MaxScrollWaitMillis: Double = 5000
}
