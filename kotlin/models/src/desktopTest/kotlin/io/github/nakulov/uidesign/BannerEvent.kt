package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.core.event.Event
import io.github.nakulov.uidesign.core.event.EventClick
import io.github.nakulov.uidesign.runtime.Payload
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Набор событий компонента продукта (docs/project/contracts/format.md, «Типы в коде»): вариант `Event` и свой
// триггер `swipe`, которого в `Event` нет.
@Serializable(with = BannerEventSerializer::class)
sealed interface BannerEvent : Event {

    @Serializable
    data class Click(
        @SerialName("payload")
        override val payload: Payload,
    ) : BannerEvent,
        EventClick

    @Serializable
    data class Swipe(
        @SerialName("payload")
        override val payload: Payload,
    ) : BannerEvent
}
