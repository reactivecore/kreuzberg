package kreuzberg

/** Something which can be subscribed. */
sealed trait Subscribeable[+T] {

  def initial: T

  /** Read the current value. */
  def read(): T

  /** Read the eager (maybe not yet propagated) value of a model. */
  def eagerValue(): T

  /** Subscribe to this Value, to be used in [[SimpleComponentBase]] */
  def subscribe()(using sc: SimpleContext): T = {
    sc.addSubscription(this)
    read()
  }

  /** Map a subscribable value to something else. */
  def map[U](fn: T => U): Subscribeable[U] = {
    Model.Mapped(this, fn)
  }

  def dependencies: Seq[Identifier]
}

object Subscribeable {

  /** Implicit conversion from constant values. */
  import scala.language.implicitConversions
  implicit def fromValue[T](value: T): Subscribeable[T] = {
    Model.constant(value)
  }
}

/**
 * A Model is something which holds a value and can be subscribed to. In contrast to channels, models carry a current
 * value and are subscribed by components. They are allowed to be singletons. They are identified using their ID. There
 * is only one model of the same id allowed within an Engine.
 *
 * Engines drop the values of models which are no longer subscribed. Values of retained models are kept (see
 * [[Model.createRetained]]).
 */
final class Model[T] private (initialValue: => T, val retained: Boolean) extends Subscribeable[T] with Identified {
  val id: Identifier = Identifier.next()

  override def hashCode(): Int = id.value

  override def equals(obj: Any): Boolean = {
    obj match {
      case c: Model[_] => id == c.id
      case _           => false
    }
  }

  override def toString: String = {
    s"M${id.value}"
  }

  override def initial: T = initialValue

  override def dependencies: Seq[Identifier] = Seq(id)

  /** Set a value from an Handler. */
  def set(value: T): Unit = {
    KreuzbergContext.get().changer.updateModel(this, _ => value)
  }

  /** Update a model from handler. */
  def update(f: T => T): Unit = {
    KreuzbergContext.get().changer.updateModel(this, f)
  }

  override def read(): T = KreuzbergContext.get().mvp.value(this)

  override def eagerValue(): T = KreuzbergContext.get().changer.eagerState(this)
}

object Model {

  case class Mapped[+U, T](
      underlying: Subscribeable[T],
      fn: T => U
  ) extends Subscribeable[U] {

    override def initial: U = fn(underlying.initial)

    override def dependencies: Seq[Identifier] = underlying.dependencies

    override def read(): U = fn(underlying.read())

    override def eagerValue(): U = fn(underlying.eagerValue())
  }

  case class Constant[+T](
      value: T
  ) extends Subscribeable[T] {

    override def subscribe()(using sc: SimpleContext): T = {
      value
    }

    override def initial: T = value

    override def dependencies: Seq[Identifier] = Nil

    override def read(): T = value

    override def eagerValue(): T = value
  }

  /** Create a constant value */
  inline def constant[T](value: T): Constant[T] = Constant(value)

  /** Create a model. */
  def create[T](initialValue: => T): Model[T] = new Model(initialValue, retained = false)

  /**
   * Create a model, whose value is kept, even if no component subscribes it. For singletons which are only read, e.g.
   * the current URL of the router.
   */
  def createRetained[T](initialValue: => T): Model[T] = new Model(initialValue, retained = true)
}
