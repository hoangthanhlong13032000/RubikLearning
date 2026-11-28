package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Facelets
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.solver.CfopSolver
import htlong.xiii.rubiklearning.domain.solver.NamedAlg
import htlong.xiii.rubiklearning.domain.solver.Solution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Kiểm tra màu người dùng tô rồi giải bằng CFOP. OLL / PLL lấy từ thư viện nên lời giải dùng đúng
 * những công thức người học thấy trong tab Công thức. Chạy trên luồng tính toán, không chặn giao diện.
 */
class SolveCubeUseCase(private val algorithms: AlgorithmRepository) {

    sealed interface Result {
        data class Solved(val start: CubeState, val solution: Solution) : Result
        data class Invalid(val errors: List<String>) : Result
    }

    private val lock = Mutex()
    private var solver: CfopSolver? = null

    suspend operator fun invoke(colors: Map<Face, List<Face?>>): Result = withContext(Dispatchers.Default) {
        when (val parsed = Facelets.parse(colors)) {
            is Facelets.Result.Invalid -> Result.Invalid(parsed.errors)
            is Facelets.Result.Valid -> {
                if (parsed.state.isSolved()) return@withContext Result.Invalid(listOf("Khối đã giải sẵn rồi."))
                val solution = try {
                    solver().solve(parsed.state)
                } catch (e: CfopSolver.UnsolvableException) {
                    return@withContext Result.Invalid(listOf("Chưa giải được khối này: ${e.message}."))
                }
                Result.Solved(parsed.state, solution)
            }
        }
    }

    private suspend fun solver(): CfopSolver = lock.withLock {
        solver ?: run {
            val sets = algorithms.groups().associate { it.id to it.set }
            val all = algorithms.algorithms()
            fun named(set: AlgSet) = all.filter { sets[it.groupId] == set }.map { NamedAlg(it.name, it.algs.first()) }
            CfopSolver(oll = named(AlgSet.OLL), pll = named(AlgSet.PLL)).also { solver = it }
        }
    }
}
