package kreuzberg

import kreuzberg.testcore.TestBase

import scala.concurrent.duration.DurationInt

class EventSourceTest extends TestBase {

  it should "keep values matching filter" in {
    // Not a channel: channel sources need WeakRef, which older Node.js versions lack
    val source = EventSource.Timer(1.second).map(_ => 0)
    transform(source.filter(_ > 1), 1) shouldBe Nil
    transform(source.filter(_ > 1), 2) shouldBe Seq(2)
  }

  it should "pass capture of window events" in {
    EventSource.Js.window("scroll", capture = true).jsEvent shouldBe JsEvent(None, "scroll", capture = true)
    EventSource.Js.window("scroll").jsEvent shouldBe JsEvent(None, "scroll")
  }

  private def transform[E](source: EventSource[E], value: Any): Seq[E] = source match {
    case t: EventSource.Transformer[?, ?] => t.asInstanceOf[EventSource.Transformer[Any, E]].f(value)
    case other                            => fail(s"No transformer: ${other}")
  }
}
