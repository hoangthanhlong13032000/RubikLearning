package htlong.xiii.rubiklearning.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import htlong.xiii.rubiklearning.RubikApplication
import htlong.xiii.rubiklearning.presentation.feature.free.FreeTurnViewModel
import htlong.xiii.rubiklearning.presentation.feature.learn.LearnViewModel
import htlong.xiii.rubiklearning.presentation.feature.library.AlgorithmDetailViewModel
import htlong.xiii.rubiklearning.presentation.feature.library.LibraryViewModel

private val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as RubikApplication).container

/** Factory cho mọi ViewModel của app; mỗi màn thêm một initializer. */
val AppViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val c = container
        FreeTurnViewModel(c.generateScramble, c.prepareAlgorithm, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
    initializer {
        val c = container
        LibraryViewModel(c.observeLibrary, c.prepareAlgorithm, c.setLearned)
    }
    initializer {
        val c = container
        AlgorithmDetailViewModel(
            savedStateHandle = createSavedStateHandle(),
            observeItem = c.observeLibraryItem,
            prepareAlgorithm = c.prepareAlgorithm,
            chooseAlg = c.chooseAlg,
            setLearned = c.setLearned,
            observeSpeed = c.observePlaybackSpeed,
            setSpeed = c.setPlaybackSpeed,
        )
    }
    initializer {
        val c = container
        LearnViewModel(c.getTracks, c.prepareAlgorithm, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
}
