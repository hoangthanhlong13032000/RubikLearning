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
import htlong.xiii.rubiklearning.presentation.feature.practice.PracticeViewModel
import htlong.xiii.rubiklearning.presentation.feature.solve.SolveViewModel
import htlong.xiii.rubiklearning.presentation.feature.timer.TimerViewModel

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
        LibraryViewModel(c.observeLibrary, c.prepareAlgorithm, c.setLearned, c.setPinned)
    }
    initializer {
        val c = container
        AlgorithmDetailViewModel(
            savedStateHandle = createSavedStateHandle(),
            observeItem = c.observeLibraryItem,
            prepareAlgorithm = c.prepareAlgorithm,
            chooseAlg = c.chooseAlg,
            setLearned = c.setLearned,
            setPinned = c.setPinned,
            observeSpeed = c.observePlaybackSpeed,
            setSpeed = c.setPlaybackSpeed,
        )
    }
    initializer {
        val c = container
        LearnViewModel(c.getTracks, c.prepareAlgorithm, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
    initializer {
        val c = container
        PracticeViewModel(c.observePracticeDeck, c.gradeCard, c.prepareAlgorithm, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
    initializer {
        val c = container
        TimerViewModel(
            c.generateScramble, c.observeSolves, c.addSolve, c.setPenalty, c.deleteSolve, c.clearSolves,
            c.observeInspection, c.setInspection,
            clock = c.monotonicClock, wallClock = c.wallClock,
        )
    }
    initializer {
        val c = container
        SolveViewModel(c.solveCube, c.generateScramble, c.observePlaybackSpeed, c.setPlaybackSpeed)
    }
}
