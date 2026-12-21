package com.ghostbug.heavyliftsapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map <NavKey, NavBackStack<NavKey>>

) {
    var topLevelRoute by topLevelRoute

    val stacksInUse :List<NavKey>
        get() = if (topLevelRoute==startRoute){
            listOf(startRoute)
        }
    else{
        listOf(startRoute,topLevelRoute)
        }

    val currentRoute: NavKey?
        get() = backStacks[topLevelRoute]?.lastOrNull()
}


@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>
): NavigationState {
    val topLevelRoute= rememberSerializable(
        startRoute,
        topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer())
    ){
        mutableStateOf(startRoute)
    }


    val backStacks= topLevelRoutes.associateWith { key ->
        rememberNavBackStack(
            key
        )
    }

    return remember(startRoute, topLevelRoutes) {
        val settingsStack = backStacks[Route.SettingsScreen]
        // Older saved stacks used Profile as the third tab root.
        if (settingsStack?.firstOrNull() == Route.ProfileScreen) {
            settingsStack.add(0, Route.SettingsScreen)
        }
        if (topLevelRoute.value == Route.ProfileScreen) {
            topLevelRoute.value = Route.SettingsScreen
        }
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks
        )
    }

    }

@Composable
fun NavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>
): SnapshotStateList<NavEntry<NavKey>> {
    val decoratedEntries = backStacks.mapValues { (_, stack) ->
        val decorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator()
        )
        rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = decorators,
            entryProvider = entryProvider
        )
    }

    return stacksInUse
        .flatMap { decoratedEntries[it] ?: emptyList() }
        .toMutableStateList()
}
