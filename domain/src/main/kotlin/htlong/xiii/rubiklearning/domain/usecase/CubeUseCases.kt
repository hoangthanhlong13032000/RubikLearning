package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.player.Playback
import kotlin.random.Random

/** Sinh chuỗi xáo trộn ngẫu nhiên. Nhận [Random] để test được kết quả cố định. */
class GenerateScrambleUseCase(private val random: Random = Random.Default) {
    operator fun invoke(length: Int = 20): List<Move> = Alg.randomScramble(length, random)
}

/**
 * Chuẩn bị phát một công thức để học: dựng tình huống bằng cách chạy ngược công thức từ khối đã giải
 * (sau khi xoay cả khối theo [prefix], vd "z2" để mặt vàng lên trên), nên phát hết công thức thì khối được giải.
 */
class PrepareAlgorithmUseCase {
    sealed interface Result {
        data class Ready(val playback: Playback) : Result
        data class Invalid(val message: String) : Result
    }

    operator fun invoke(alg: String, prefix: String = ""): Result {
        val moves = try {
            Alg.parse(alg)
        } catch (e: Alg.ParseException) {
            return Result.Invalid(e.message ?: "Công thức không hợp lệ")
        }
        if (moves.isEmpty()) return Result.Invalid("Công thức đang trống")
        val start = CubeState.SOLVED.apply(prefix).apply(Alg.invert(moves))
        return Result.Ready(Playback(start, moves))
    }
}
