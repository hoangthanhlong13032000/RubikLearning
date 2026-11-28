package htlong.xiii.rubiklearning.presentation.components.cube

import htlong.xiii.rubiklearning.domain.cube.Axis
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Mat3
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.Vec3
import kotlin.math.cos
import kotlin.math.sin

/** Góc nhìn khối, tính bằng độ. Mặc định thấy được U, F và R. */
data class ViewAngles(val yaw: Float = -35f, val pitch: Float = -28f) {
    /**
     * Kéo [dx], [dy] (dp, dương = sang phải / xuống dưới) thì mặt khối đi theo ngón tay.
     * Với góc nhìn Ry(yaw) rồi Rx(pitch) và trục y hướng xuống: điểm giữa mặt trước có x = sin(yaw) và y = -sin(pitch),
     * nên kéo sang phải phải tăng yaw, kéo xuống phải giảm pitch.
     */
    fun dragBy(dx: Float, dy: Float) = copy(
        yaw = yaw + dx * DEGREES_PER_DP,
        pitch = (pitch - dy * DEGREES_PER_DP).coerceIn(-85f, 85f),
    )

    private companion object {
        const val DEGREES_PER_DP = 0.45f
    }
}

/** Một lượt đang quay dở: [progress] từ 0 tới 1. */
data class TurnAnimation(val move: Move, val progress: Float)

/**
 * Một tứ giác cần vẽ, đã chiếu xuống mặt phẳng. [color] null nghĩa là phần nhựa đen của viên;
 * [dimmed] nghĩa là ô màu nằm ngoài nhóm đang học (xem [StickerMask]) và nên tô xám.
 */
class ProjectedQuad(val points: FloatArray, val color: Face?, val depth: Float, val dimmed: Boolean = false)

/**
 * Chiếu khối 3D xuống 2D, trả về các tứ giác **đã sắp từ xa tới gần** (thuật toán của hoạ sĩ) và đã bỏ mặt quay lưng.
 * Toạ độ ra nằm trong hệ đơn vị: (0,0) là tâm khối, khối rộng khoảng ±1.8; nơi vẽ tự nhân tỉ lệ.
 *
 * Hàm thuần, không phụ thuộc Compose, để test được.
 */
object CubeProjection {

    private const val CAMERA = 9f      // khoảng cách camera tới tâm khối (đơn vị = cạnh một viên)
    private const val HALF = 0.5f      // nửa cạnh một viên
    private const val STICKER = 0.42f  // nửa cạnh ô màu, nhỏ hơn viên để lộ viền đen
    private const val LIFT = 0.505f    // ô màu nổi lên trên mặt nhựa một chút

    fun project(
        state: CubeState,
        view: ViewAngles,
        turn: TurnAnimation? = null,
        mask: StickerMask = StickerMask.ALL,
    ): List<ProjectedQuad> {
        val yaw = Math.toRadians(view.yaw.toDouble())
        val pitch = Math.toRadians(view.pitch.toDouble())
        val view3 = Rot.y(yaw.toFloat()).then(Rot.x(pitch.toFloat()))
        val quads = ArrayList<ProjectedQuad>(26 * 12)

        for (c in state.cubies) {
            val spinning = turn != null && c.pos[turn.move.axis] in turn.move.layers
            val anim = if (spinning) {
                Rot.about(turn!!.move.axis, (turn.move.turns * turn.progress * Math.PI / 2).toFloat())
            } else Rot.IDENTITY
            val toView = anim.then(view3)

            for (localNormal in NORMALS) {
                val worldNormal = c.rot * localNormal
                val n = toView.apply(worldNormal.f())
                val center = toView.apply(add(c.pos.f(), scale(worldNormal.f(), HALF)))
                // Mặt quay lưng về camera thì bỏ (so với tia nhìn từ camera tới tâm mặt).
                if (dot(n, floatArrayOf(-center[0], -center[1], CAMERA - center[2])) <= 0f) continue

                val axisOf = Axis.entries.first { localNormal[it] != 0 }
                val stickerFace = if (c.home[axisOf] == localNormal[axisOf]) Face.of(localNormal) else null

                quads += quad(c.pos, c.rot, localNormal, HALF, HALF, toView, null)
                if (stickerFace != null) {
                    quads += quad(c.pos, c.rot, localNormal, LIFT, STICKER, toView, stickerFace, !mask.shows(c.home, localNormal))
                }
            }
        }
        quads.sortBy { it.depth }
        return quads
    }

    private fun quad(
        pos: Vec3, rot: Mat3, normal: Vec3,
        lift: Float, half: Float, toView: Rot, color: Face?, dimmed: Boolean = false,
    ): ProjectedQuad {
        val (u, v) = tangents(normal)
        val pts = FloatArray(8)
        var depth = 0f
        CORNERS.forEachIndexed { i, (su, sv) ->
            // Góc trong hệ toạ độ của viên, xoay theo hướng hiện tại của viên rồi dời tới vị trí của viên.
            val local = add(scale(normal.f(), lift), add(scale(u.f(), su * half), scale(v.f(), sv * half)))
            val world = add(pos.f(), rotate(rot, local))
            val p = toView.apply(world)
            val k = CAMERA / (CAMERA - p[2])
            pts[i * 2] = p[0] * k
            pts[i * 2 + 1] = p[1] * k
            depth += p[2]
        }
        // Ô màu nổi trên mặt nhựa nên được cộng chút độ sâu để luôn vẽ sau (đè lên) mặt nhựa của chính nó.
        return ProjectedQuad(pts, color, depth / 4f + if (color != null) 0.001f else 0f, dimmed)
    }

    private val NORMALS = Face.entries.map { it.normal }
    private val CORNERS = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)

    private fun tangents(n: Vec3): Pair<Vec3, Vec3> = when {
        n.x != 0 -> Vec3(0, 1, 0) to Vec3(0, 0, 1)
        n.y != 0 -> Vec3(1, 0, 0) to Vec3(0, 0, 1)
        else -> Vec3(1, 0, 0) to Vec3(0, 1, 0)
    }

    private fun Vec3.f() = floatArrayOf(x.toFloat(), y.toFloat(), z.toFloat())
    private fun add(a: FloatArray, b: FloatArray) = floatArrayOf(a[0] + b[0], a[1] + b[1], a[2] + b[2])
    private fun scale(a: FloatArray, k: Float) = floatArrayOf(a[0] * k, a[1] * k, a[2] * k)
    private fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
    private fun rotate(m: Mat3, v: FloatArray) = FloatArray(3) { r ->
        m[r, 0] * v[0] + m[r, 1] * v[1] + m[r, 2] * v[2]
    }
}

/** Ma trận xoay số thực 3x3 (cùng quy ước chiều với Mat3.QUARTER của domain). */
internal class Rot(private val m: FloatArray) {
    fun apply(v: FloatArray) = FloatArray(3) { r -> m[r * 3] * v[0] + m[r * 3 + 1] * v[1] + m[r * 3 + 2] * v[2] }

    /** Làm phép này trước, rồi tới [next]. */
    fun then(next: Rot) = Rot(FloatArray(9) { i ->
        val r = i / 3
        val c = i % 3
        next.m[r * 3] * m[c] + next.m[r * 3 + 1] * m[3 + c] + next.m[r * 3 + 2] * m[6 + c]
    })

    companion object {
        val IDENTITY = Rot(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
        fun x(a: Float): Rot { val c = cos(a); val s = sin(a); return Rot(floatArrayOf(1f, 0f, 0f, 0f, c, -s, 0f, s, c)) }
        fun y(a: Float): Rot { val c = cos(a); val s = sin(a); return Rot(floatArrayOf(c, 0f, s, 0f, 1f, 0f, -s, 0f, c)) }
        fun z(a: Float): Rot { val c = cos(a); val s = sin(a); return Rot(floatArrayOf(c, -s, 0f, s, c, 0f, 0f, 0f, 1f)) }
        fun about(axis: Axis, a: Float) = when (axis) {
            Axis.X -> x(a)
            Axis.Y -> y(a)
            Axis.Z -> z(a)
        }
    }
}
