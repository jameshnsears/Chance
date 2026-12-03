package com.github.jameshnsears.chance.ui.initialize

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.error.toChanceError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber
import java.io.IOException
import java.util.concurrent.TimeoutException
import kotlin.time.Duration.Companion.milliseconds

class InitializeViewModel(
    application: Application,
    private val initializeRepository: suspend (Context) -> Result<ChanceRepository>,
    private val recoveryDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AndroidViewModel(application) {
    private val repositoryViewModelStore = ViewModelStore()
    val repositoryViewModelStoreOwner: ViewModelStoreOwner =
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore
                get() = repositoryViewModelStore
        }

    companion object {
        fun Factory(
            application: Application,
            initializeRepository: suspend (Context) -> Result<ChanceRepository>,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    InitializeViewModel(application, initializeRepository)
                }
            }
    }

    sealed interface UiState {
        data object Loading : UiState

        data class Success(
            val components: ChanceRepository,
        ) : UiState

        data class Error(
            val error: ChanceError,
        ) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        launchInitialization()
    }

    private fun launchInitialization() {
        viewModelScope.launch {
            Timber.d("Repository initialization started")
            val result =
                try {
                    withTimeout(AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS.milliseconds) {
                        initializeRepository(getApplication())
                    }
                } catch (exception: TimeoutCancellationException) {
                    Timber.e(
                        exception,
                        "Repository initialization timed out after %d ms",
                        AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS,
                    )
                    Result.failure(
                        ChanceErrorException(
                            ChanceError.system(
                                TimeoutException(
                                    "Repository initialization timed out after ${AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS}ms",
                                ),
                            ),
                        ),
                    )
                }

            _uiState.value =
                result.fold(
                    onSuccess = { components ->
                        Timber.d("Repository initialized")
                        UiState.Success(components)
                    },
                    onFailure = { error ->
                        UiState.Error(error.toChanceError())
                    },
                )
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun recreateRepositoryWithDefaults() {
        val current = _uiState.value as? UiState.Success ?: return
        repositoryViewModelStore.clear()
        _uiState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val result =
                    withContext(recoveryDispatcher) {
                        current.components.close()
                        val databaseFile = context.getDatabasePath(RepositoryFactory.DATABASE_NAME)
                        if (
                            !context.deleteDatabase(RepositoryFactory.DATABASE_NAME) &&
                            listOf(
                                databaseFile,
                                java.io.File("${databaseFile.path}-wal"),
                                java.io.File("${databaseFile.path}-shm"),
                            ).any { it.exists() }
                        ) {
                            throw IOException("Unable to remove the damaged local database")
                        }
                        try {
                            withTimeout(AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS.milliseconds) {
                                initializeRepository(context)
                            }
                        } catch (exception: TimeoutCancellationException) {
                            Timber.e(
                                exception,
                                "Repository recovery timed out after %d ms",
                                AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS,
                            )
                            Result.failure(
                                ChanceErrorException(
                                    ChanceError.system(
                                        TimeoutException(
                                            "Repository recovery timed out after ${AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS}ms",
                                        ),
                                    ),
                                ),
                            )
                        }
                    }

                _uiState.value =
                    result.fold(
                        onSuccess = { components ->
                            Timber.i("Repository recreated from bundled defaults")
                            UiState.Success(components)
                        },
                        onFailure = { error ->
                            UiState.Error(error.toChanceError())
                        },
                    )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Failed to recreate repository from bundled defaults")
                _uiState.value = UiState.Error(exception.toChanceError())
            }
        }
    }

    override fun onCleared() {
        repositoryViewModelStore.clear()
        (_uiState.value as? UiState.Success)?.components?.close()
    }
}
