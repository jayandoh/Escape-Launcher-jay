package com.geecee.escapelauncher.core.domain.search

import com.geecee.escapelauncher.core.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull

/**
 * The apps matching a search, paired with the exact query they were computed for
 */
data class AppSearchResult(
    val query: String,
    val apps: List<InstalledApp>
)

/**
 * The app "Quick search" should open for this result: the only match for a query of two or more characters
 */
fun AppSearchResult.quickSearchMatch(): InstalledApp? =
    if (query.trim().length >= 2) apps.singleOrNull() else null

/**
 * The apps "Quick search" should open as these results come in, while [enabled].
 *
 * Only the first result for each query counts, so an app is opened because of what was typed, never because
 * the list changed under the same query, e.g. when another match is hidden or uninstalled.
 */
fun Flow<AppSearchResult>.quickSearchMatches(enabled: Flow<Boolean>): Flow<InstalledApp> =
    combine(distinctUntilChangedBy { it.query }, enabled) { result, on ->
        if (on) result.quickSearchMatch() else null
    }.distinctUntilChanged().filterNotNull()
