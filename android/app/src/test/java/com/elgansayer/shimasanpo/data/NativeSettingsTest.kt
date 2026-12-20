package com.elgansayer.shimasanpo.data

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeSettingsTest {
    @Test fun appTextSizeRoundTripsAndRejectsUnknownSizes() {
        val base = NativeSettings()
        assertEquals(100, base.textScale)
        for (size in NativeSettings.TEXT_SCALES) {
            assertEquals(size, NativeSettings.fromJson(base.copy(textScale = size).toJson(), base).textScale)
        }
        assertEquals(100, NativeSettings.fromJson(buildJsonObject { put("textScale", 400) }, base).textScale)
        assertEquals(100, NativeSettings.fromJson(buildJsonObject { put("textScale", JsonPrimitive("big")) }, base).textScale)
        assertEquals(130, NativeSettings.fromJson(buildJsonObject { }, base.copy(textScale = 130)).textScale)
    }
}
