package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals

class GreetingTest {
    @Test
    fun greetingIncludesTheRecipient() {
        assertEquals("Hello, Albatros!", sayHello("Albatros"))
    }
}
