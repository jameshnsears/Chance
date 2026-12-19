package com.github.jameshnsears.chance.data.repository.preview.datasource

import android.content.Context
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class PreviewRepositoryStateStore private constructor(
    support: PreviewRepositorySupport,
) : SettingsRepository by support.settingsRepository,
    SetRepository by support.setRepository,
    ImageRepository by support.imageRepository,
    CollectionRepository by support.collectionRepository,
    PlayRepository by support.playRepository,
    LockedPlayRepository by support.lockedPlayRepository,
    RepositoryStateStore by support.repositoryStateStore {
    constructor(
        context: Context? = null,
        stateFlow: MutableStateFlow<PreviewRepositoryState>,
    ) : this(PreviewRepositorySupport(context, stateFlow))
}

private class PreviewRepositorySupport(
    context: Context?,
    stateFlow: MutableStateFlow<PreviewRepositoryState>,
) {
    val repositoryStateStore = PreviewRepositoryStatePersistence(context, stateFlow)
    val settingsRepository: SettingsRepository = PreviewSettingsRepository(stateFlow)
    val setRepository: SetRepository = PreviewSetRepository(stateFlow, repositoryStateStore)
    val imageRepository: ImageRepository = PreviewImageRepository(stateFlow)
    val collectionRepository: CollectionRepository = PreviewCollectionRepository(stateFlow)
    val playRepository: PlayRepository = PreviewPlayRepository(stateFlow)
    val lockedPlayRepository: LockedPlayRepository = PreviewLockedPlayRepository(stateFlow)
}
