package cz.jonas.bakaplus.ui.navigation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey, Parcelable {
    @Parcelize
    @Serializable
    data object Main : Route

    @Parcelize
    @Serializable
    data object Login : Route

    @Parcelize
    @Serializable
    data object Komens : Route

    @Parcelize
    @Serializable
    data object Absence : Route

    @Parcelize
    @Serializable
    data object Measures : Route

    @Parcelize
    @Serializable
    data object Certificates : Route

    @Parcelize
    @Serializable
    data object Strava : Route

    @Parcelize
    @Serializable
    data object History : Route

    @Parcelize
    @Serializable
    data object Omluvenky : Route

    @Parcelize
    @Serializable
    data object Accounts : Route

    @Parcelize
    @Serializable
    data object Settings : Route

    @Parcelize
    @Serializable
    data object About : Route
}
