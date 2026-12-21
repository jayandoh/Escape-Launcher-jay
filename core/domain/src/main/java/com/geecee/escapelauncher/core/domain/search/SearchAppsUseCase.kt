package com.geecee.escapelauncher.core.domain.search

import com.geecee.escapelauncher.core.domain.apps.GetArchivedAppsUseCase
import com.geecee.escapelauncher.core.domain.repository.android.AppsRepository
import com.geecee.escapelauncher.core.domain.repository.db.ModifiedAppsRepository
import com.geecee.escapelauncher.core.model.InstalledApp
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/***
 * Use case to return all installed apps filtered with a query. Archived apps are left out, see [GetArchivedAppsUseCase]
 */
class SearchAppsUseCase @Inject constructor(
    private val appsRepository: AppsRepository,
    private val modifiedAppsRepository: ModifiedAppsRepository
) {
    operator fun invoke(queryFlow: Flow<String>, showHiddenFlow: Flow<Boolean>): Flow<List<InstalledApp>> =
        withQuery(queryFlow, showHiddenFlow).map { it.apps }

    /**
     * Same as [invoke], but each result carries the query it was computed for
     */
    fun withQuery(queryFlow: Flow<String>, showHiddenFlow: Flow<Boolean>): Flow<AppSearchResult> {
        return combine(
            appsRepository.mainUserApps.map { apps -> apps.filterNot { it.isArchived } },
            modifiedAppsRepository.getHiddenPackageIdsFlow(),
            queryFlow,
            showHiddenFlow
        ) { allApps, hiddenIds, rawQuery, showHidden ->
            val query = rawQuery.trim()
            val hiddenSet = hiddenIds.toSet()

            val filtered = if (query.isBlank()) {
                allApps.filter { !hiddenSet.contains(it.packageName) }
            } else {
                allApps.filter { app ->
                    val isHidden = hiddenSet.contains(app.packageName)
                    val matchesQuery = fuzzyMatch(app.displayName, query)
                    matchesQuery && (!isHidden || showHidden)
                }
            }

            val sorted = if (query.isNotBlank()) {
                sortAppsByRelevance(filtered, query)
            } else {
                filtered
            }
            AppSearchResult(rawQuery, sorted)
        }
    }
}
