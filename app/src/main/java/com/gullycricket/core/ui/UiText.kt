package com.gullycricket.core.ui

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Text a ViewModel wants on screen. ViewModels never resolve strings themselves
 * (guidelines §5); the UI turns this into a String with [asString].
 *
 * An argument may itself be a [UiText] ("%1$s won the toss" with a team name that falls back to
 * "Team 1"); it is resolved first.
 */
@Immutable
sealed interface UiText {
    @Immutable
    data class Dynamic(val value: String) : UiText

    @Immutable
    data class StringResource(
        @StringRes val id: Int,
        val args: ImmutableList<Any> = persistentListOf()
    ) : UiText

    /** Text with a count, worded to match it: "1 wicket", "5 wickets". */
    @Immutable
    data class PluralResource(
        @PluralsRes val id: Int,
        val quantity: Int,
        val args: ImmutableList<Any> = persistentListOf()
    ) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.StringResource -> stringResource(id, *resolve(args))
    is UiText.PluralResource -> pluralStringResource(id, quantity, *resolve(args))
}

/** For code outside composition, such as showing a snackbar from an effect. */
fun UiText.asString(context: Context): String = when (this) {
    is UiText.Dynamic -> value

    is UiText.StringResource -> context.getString(id, *resolve(args, context))

    is UiText.PluralResource ->
        context.resources.getQuantityString(id, quantity, *resolve(args, context))
}

@Composable
private fun resolve(args: ImmutableList<Any>): Array<Any> =
    args.map { arg -> if (arg is UiText) arg.asString() else arg }.toTypedArray()

private fun resolve(args: ImmutableList<Any>, context: Context): Array<Any> =
    args.map { arg -> if (arg is UiText) arg.asString(context) else arg }.toTypedArray()
