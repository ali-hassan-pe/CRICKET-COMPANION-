package com.yourcompany.androidbase.extensionmodule

val String.Companion.empty: String get() = ""

fun String?.safeGet(): String = this ?: String.empty
