package com.gullycricket.domain.common

import javax.inject.Qualifier

/**
 * Marks the dispatcher for CPU work, such as building hundreds of history cards, so it never runs
 * on the main thread and classes get it injected instead of hardcoding it.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
