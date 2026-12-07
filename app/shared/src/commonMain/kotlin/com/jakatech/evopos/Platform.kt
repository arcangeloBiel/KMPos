package com.jakatech.evopos

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
