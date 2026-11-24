package com.gullycricket.extensionmodule

val String.Companion.empty: String get() = ""

fun String?.safeGet(): String = this ?: String.empty
