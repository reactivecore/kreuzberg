package kreuzberg.extras

import kreuzberg.*
import kreuzberg.scalatags.*

/**
 * The main router implementation.
 *
 * @param routes
 *   the different routes
 * @param settings
 *   the settings
 */
case class MainRouter(
    routes: Vector[Route],
    settings: RouterSettings
) extends SimpleComponentBase {

  /** The current Routing State. */
  private[extras] val routingStateModel = Model.create[RoutingState](RoutingState.Empty)

  override def assemble(using sc: SimpleContext): Html = {
    val routingState = subscribe(routingStateModel)
    Logger.debug(s"Assembling RouterBase with value ${routingState} on model ${routingStateModel.id}")

    val result = routingState.result(settings)

    routingState match {
      case RoutingState.Empty      =>
        val url = BrowserRouting.getCurrentResource()
        handlePath(false, url)
      case f: RoutingState.Forward =>
        if (f.replaceHistory) Router.gotoReplace(f.url)
        else Router.goto(f.url)
      case _                       =>
    }

    addHandler(Router.gotoChannel) { url =>
      handlePath(true, url)
    }

    addHandler(Router.gotoReplaceChannel) { url =>
      handlePath(false, url)
      val target = routingStateModel.read().result(settings)
      replaceUrl(url, target)
    }

    addHandlerAny(Router.reloadChannel) {
      handlePath(false, Router.currentUrl.read())
    }

    addHandler(Router.requestTitle) { title =>
      BrowserRouting.setDocumentTitle(settings.titlePrefix + title)
    }

    addHandlerAny(EventSource.Js.window("popstate")) {
      val url = BrowserRouting.getCurrentResource()
      if (keepsPage(url)) {
        // E.g. an anchor link: the browser scrolls, re-routing would only re-render the page
        Router.currentUrl.set(url)
      } else {
        handlePath(false, url)
      }
    }

    addHandler(RouteLink.navigations) { path =>
      Router.goto(UrlResource(path))
    }

    BrowserRouting.setDocumentTitle(settings.titlePrefix + result.title)
    MetaUtil.injectMetaData(result.meta)
    Router.statusCode.set(routingState.statusCode(settings))

    div(result.component)
  }

  /**
   * Handle a Path change request
   *
   * @param pushState
   *   also push state to Browser History
   * @param url
   *   the URL where to go to.
   */
  protected def handlePath(pushState: Boolean, url: UrlResource): Unit = {
    Router.currentUrl.set(url)

    routingStateModel.read() match {
      case RoutingState.Loaded(_, result, route) if route.update(url) =>
        if (pushState) pushUrl(url, result)
      case _                                                          =>
      // Nothing
    }

    val state = RoutingState.decideAndUpdate(url, routes, routingStateModel)

    if (pushState) {
      val intermediate = state.result(settings)
      pushUrl(url, intermediate)
    }
  }

  /**
   * Only the fragment changed, and the route shows the same page for it. Routes whose page depends on the fragment are
   * routed again. Lazy routes are not, as that would load them again.
   */
  private def keepsPage(url: UrlResource): Boolean = routingStateModel.read() match {
    case RoutingState.Loaded(shown, result, route) if shown.path == url.path && shown.query == url.query =>
      route.target(url) match {
        case Right(eager: RoutingResult) => eager == result
        case Right(target)               => target.forward.isEmpty
        case Left(_)                     => false
      }
    case _                                                                                               => false
  }

  private def pushUrl(url: UrlResource, routingTarget: RoutingTarget): Unit = {
    val currentPath = BrowserRouting.getCurrentResource()

    if (url != currentPath) {
      Logger.debug(s"Push state ${routingTarget.preTitle}/${url}")
      BrowserRouting.pushState(routingTarget.preTitle, url.str)
    }
  }

  private def replaceUrl(url: UrlResource, routingTarget: RoutingTarget): Unit = {
    val currentPath = BrowserRouting.getCurrentResource()
    if (url != currentPath) {
      Logger.debug(s"Replace state ${routingTarget.preTitle}/${url}")
      BrowserRouting.replaceState(routingTarget.preTitle, url.str)
    }
  }
}
