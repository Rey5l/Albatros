package org.reysl.albatros

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
