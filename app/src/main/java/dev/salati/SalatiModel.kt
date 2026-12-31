package dev.salati

import android.net.Uri
import androidx.lifecycle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class State(
    val config: Config,
    val display: Display,
    val rows: List<PrayerRecord>,
    val stats: Map<Long, DailyStatistics>,
)

@HiltViewModel
class SalatiModel @Inject constructor(private val repo: Repository) : ViewModel() {
    val state =
        combine(repo.config, repo.display, repo.records, repo.stats, ::State)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    private val results =
        kotlinx.coroutines.channels.Channel<Boolean>(kotlinx.coroutines.channels.Channel.BUFFERED)
    val feedback = results.receiveAsFlow()

    fun reportFailure() {
        results.trySend(false)
    }

    private fun task(report: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                block()
                if (report) results.send(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                results.send(false)
            }
        }
    }

    fun appearance(d: Display) = task { repo.appearance(d) }

    fun update(change: (Config) -> Config) = task {
        repo.update(change)
        repo.refresh()
    }

    fun resume() = task { repo.refresh() }

    fun save(row: PrayerRecord, delete: Boolean = false) = task { repo.record(row, delete) }

    fun file(uri: Uri, action: Action) = task(true) { repo.transfer(uri, action) }
}
