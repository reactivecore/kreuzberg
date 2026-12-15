package kreuzberg.engine

import kreuzberg.*

/**
 * Simple holder for model values.
 *
 * @param retained
 *   ids of retained models with a value, see [[Model.createRetained]]
 */
private[kreuzberg] case class ModelValues(
    modelValues: Map[Identifier, Any] = Map.empty,
    retained: Set[Identifier] = Set.empty
) {
  self =>

  def withModelValue[M](model: Model[M], value: M): ModelValues = {
    copy(
      modelValues = modelValues + (model.id -> value),
      retained = if (model.retained) retained + model.id else retained
    )
  }

  /** Drop the values of models, which are neither subscribed nor retained. */
  def collectGarbage(subscribed: Set[Identifier]): ModelValues = {
    copy(modelValues = modelValues.view.filterKeys(id => subscribed.contains(id) || retained.contains(id)).toMap)
  }

  /** Returns the value of a model. */
  def value[M](model: Model[M]): M = {
    modelValues.get(model.id) match {
      case Some(ok) => ok.asInstanceOf[M]
      case None     =>
        model.initial
    }
  }

  /** Convert to a ModelValueProvider. */
  def toModelValueProvider: ModelValueProvider = {
    new ModelValueProvider {
      override def modelValue[M](model: Model[M]): M = {
        self.value(model)
      }
    }
  }
}
