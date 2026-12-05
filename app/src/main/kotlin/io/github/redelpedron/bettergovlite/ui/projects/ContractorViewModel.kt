package io.github.redelpedron.bettergovlite.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.DirItem
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The open contractor: its profile from the contractors index and all its
 * flood control projects. One instance serves every contractor, so only the
 * one on screen stays in memory.
 */
class ContractorViewModel(private val api: BetterGovApi) : ViewModel() {

    data class Data(val profile: DirItem?, val projects: List<FloodProject>)

    data class Shown(val name: String?, val state: UiState<Data>)

    private val _state = MutableStateFlow(Shown(null, UiState.Idle))
    val state: StateFlow<Shown> = _state.asStateFlow()

    private var job: Job? = null

    /** Loads [name], unless it is already shown or loading. */
    fun open(name: String) {
        val now = _state.value
        if (now.name == name && now.state !is UiState.Failure) return
        load(name)
    }

    fun retry() {
        _state.value.name?.let(::load)
    }

    private fun load(name: String) {
        job?.cancel()
        _state.value = Shown(name, UiState.Loading)
        job = viewModelScope.launch {
            val result = apiCall {
                coroutineScope {
                    // A missing profile is normal; only the project list is required.
                    val profile = async {
                        try {
                            api.contractorProfile(name)
                        } catch (_: ApiException) {
                            null
                        }
                    }
                    val projects = async { api.contractorProjects(name) }
                    Data(profile.await(), projects.await())
                }
            }
            _state.value = Shown(name, result.toUiState())
        }
    }
}
