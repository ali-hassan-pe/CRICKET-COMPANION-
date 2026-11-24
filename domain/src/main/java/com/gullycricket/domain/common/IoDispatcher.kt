package com.gullycricket.domain.common

import javax.inject.Qualifier

/** Marks the dispatcher for disk work, so classes get it injected instead of hardcoding it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
