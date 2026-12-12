package com.callisto.keys.keyboard.engine.layout

/**
 * Relative width specification for a key inside a [KeyboardRow].
 */
sealed class KeySize(val weight: Float) {
    init {
        require(weight > 0f) { "KeySize weight must be positive, got $weight" }
    }

    data object Standard : KeySize(1.0f)
    data object Medium : KeySize(1.25f)
    data object Wide : KeySize(1.5f)
    data object Spacebar : KeySize(4.0f)
    data class Custom(val customWeight: Float) : KeySize(customWeight)

    override fun equals(other: Any?): Boolean =
        this === other || (other is KeySize && other::class == this::class && other.weight == weight)

    override fun hashCode(): Int = 31 * this::class.hashCode() + weight.hashCode()
}
