package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.Serializable

/**
 * Данные приложения: реализуют модели приложения (docs/project/contracts/format.md, «Примитивные типы»). В JSON —
 * сериализатором типа, зарегистрированного в `UiDesignJson { payload<…>() }`.
 */
@Serializable(with = PayloadSerializer::class)
public interface Payload
