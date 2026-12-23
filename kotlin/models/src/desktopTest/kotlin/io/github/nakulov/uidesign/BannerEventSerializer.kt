package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

// Сериализатор набора продукта — наследник `OneOfSerializer`, как у сгенерированных наборов.
object BannerEventSerializer : OneOfSerializer<BannerEvent>(
    serialName = "ProductBanner/BannerEvent",
    variants = listOf(
        OneOfVariant.Data(
            name = "click",
            type = BannerEvent.Click::class,
            serializer = serializer<BannerEvent.Click>(),
        ),
        OneOfVariant.Data(
            name = "swipe",
            type = BannerEvent.Swipe::class,
            serializer = serializer<BannerEvent.Swipe>(),
        ),
    ),
)
