package htlong.xiii.rubiklearning.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import htlong.xiii.rubiklearning.RubikApplication
import htlong.xiii.rubiklearning.presentation.feature.free.FreeTurnViewModel

private val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as RubikApplication).container

/** Factory cho mọi ViewModel của app; mỗi màn thêm một initializer. */
val AppViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val c = container
        FreeTurnViewModel(c.generateScramble, c.prepareAlgorithm, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
}
