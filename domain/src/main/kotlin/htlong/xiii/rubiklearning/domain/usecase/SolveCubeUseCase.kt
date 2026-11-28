package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Facelets
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.solver.CfopSolver
import htlong.xiii.rubiklearning.domain.solver.NamedAlg
import htlong.xiii.rubiklearning.domain.solver.Solution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Kiểm tra màu người dùng tô rồi giải bằng CFOP. OLL / PLL lấy từ thư viện, ưu tiên **đúng cách xoay người học
 * đã chọn** ở tab Công thức, nên lời giải dùng công thức họ đang luyện. Chạy trên luồng tính toán, không chặn giao diện.
 */
class SolveCubeUseCase(private val observeLibrary: ObserveLibraryUseCase) {

    sealed interface Result {
        data class Solved(val start: CubeState, val solution: Solution) : Result
        data class Invalid(val errors: List<String>) : Result
    }

    private val lock = Mutex()
    private var solver: CfopSolver? = null
    private var solverKey: List<String>? = null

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

    /** Dựng lại bộ giải khi người học đổi cách xoay; không thì dùng lại bản đã dựng. */
    private suspend fun solver(): CfopSolver = lock.withLock {
        val items = observeLibrary().first()
        fun named(set: AlgSet): List<NamedAlg> {
            val inSet = items.filter { it.group.set == set }
            // Cách đã chọn của mọi trường hợp đứng trước; các cách khác chỉ để dự phòng.
            return inSet.map { NamedAlg(it.algorithm.name, it.chosenAlg) } +
                inSet.flatMap { item -> (item.algorithm.algs - item.chosenAlg).map { NamedAlg(item.algorithm.name, it) } }
        }
        val oll = named(AlgSet.OLL)
        val pll = named(AlgSet.PLL)
        val key = (oll + pll).map { it.alg }
        solver?.takeIf { key == solverKey } ?: CfopSolver(oll, pll).also { solver = it; solverKey = key }
    }
}
