package htlong.xiii.rubiklearning.domain.cube

/**
 * Chuyển 54 ô màu người dùng tô (hình trải 6 mặt) thành [CubeState], và kiểm tra khối đó có thể tồn tại trên khối thật.
 *
 * Màu được gọi theo mặt của nó khi khối đã giải (Face.U = trắng, Face.F = xanh lá...). Vị trí 9 ô mỗi mặt theo thứ tự
 * của [CubeState.gridFor]. Ô chưa tô là null.
 */
object Facelets {

    sealed interface Result {
        data class Valid(val state: CubeState) : Result
        data class Invalid(val errors: List<String>) : Result
    }

    val COLOR_NAME = mapOf(
        Face.U to "trắng", Face.D to "vàng", Face.F to "xanh lá", Face.B to "xanh dương", Face.R to "đỏ", Face.L to "cam",
    )
    private val FACE_NAME = mapOf(
        Face.U to "trên", Face.D to "dưới", Face.F to "trước", Face.B to "sau", Face.R to "phải", Face.L to "trái",
    )

    /** Màu của khối [state], theo đúng định dạng mà [parse] nhận. */
    fun of(state: CubeState): Map<Face, List<Face?>> = Face.entries.associateWith { state.faceColors(it) }

    fun parse(colors: Map<Face, List<Face?>>): Result {
        val errors = mutableListOf<String>()
        val sticker = HashMap<Pair<Vec3, Vec3>, Face>() // (vị trí, hướng) → màu
        var empty = 0
        for (face in Face.entries) {
            val cells = colors[face] ?: List(9) { null }
            require(cells.size == 9) { "mặt $face cần 9 ô" }
            CubeState.gridFor(face).zip(cells).forEach { (pos, c) ->
                if (c == null) empty++ else sticker[pos to face.normal] = c
            }
        }
        if (empty > 0) return Result.Invalid(listOf("Còn $empty ô chưa tô màu."))

        val counts = sticker.values.groupingBy { it }.eachCount()
        Face.entries.forEach { c ->
            val n = counts[c] ?: 0
            if (n != 9) errors += "Màu ${COLOR_NAME[c]} có $n ô (cần đúng 9)."
        }
        if (errors.isNotEmpty()) return Result.Invalid(errors)

        // Tâm quyết định hướng cầm khối: phải là một phép xoay thật (không phải ảnh gương).
        val centerColor = Face.entries.associateWith { f -> sticker.getValue(f.normal to f.normal) }
        val frame = Mat3.ROTATIONS.firstOrNull { r -> Face.entries.all { f -> r * centerColor.getValue(f).normal == f.normal } }
            ?: return Result.Invalid(listOf("Màu các ô tâm không khớp với khối chuẩn (trắng đối vàng, xanh lá đối xanh dương, đỏ đối cam)."))

        val cubies = mutableListOf<Cubie>()
        val used = HashMap<Vec3, Vec3>() // home → vị trí đầu tiên gặp
        for (x in -1..1) for (y in -1..1) for (z in -1..1) {
            val pos = Vec3(x, y, z)
            if (pos == Vec3(0, 0, 0)) continue
            val normals = Axis.entries.filter { pos[it] != 0 }.map { Vec3.unit(it, pos[it]) }
            if (normals.size == 1) {
                cubies += Cubie(home = frame.transpose() * pos, pos = pos, rot = frame)
                continue
            }
            val seen = normals.map { n -> n to sticker.getValue(pos to n) } // (hướng thế giới, màu)
            val home = Vec3(
                seen.firstNotNullOfOrNull { (_, c) -> c.normal.x.takeIf { it != 0 } } ?: 0,
                seen.firstNotNullOfOrNull { (_, c) -> c.normal.y.takeIf { it != 0 } } ?: 0,
                seen.firstNotNullOfOrNull { (_, c) -> c.normal.z.takeIf { it != 0 } } ?: 0,
            )
            val names = seen.joinToString("–") { COLOR_NAME.getValue(it.second) }
            val where = normals.joinToString("–") { n -> FACE_NAME.getValue(Face.of(n)) }
            // Viên thật phải có đúng một màu trên mỗi trục, và hai màu đối nhau không thể chung một viên.
            val axesUsed = seen.map { (_, c) -> Axis.entries.first { c.normal[it] != 0 } }.toSet()
            val rot = if (axesUsed.size == seen.size) {
                Mat3.ROTATIONS.firstOrNull { r -> seen.all { (n, c) -> r * c.normal == n } && r * home == pos }
            } else null
            if (rot == null) {
                errors += "Viên ở góc/cạnh $where có màu $names: không có viên nào như vậy."
                continue
            }
            used[home]?.let {
                errors += "Viên $names xuất hiện hai lần."
            } ?: run { used[home] = pos }
            cubies += Cubie(home = home, pos = pos, rot = rot)
        }
        if (errors.isNotEmpty()) return Result.Invalid(errors.distinct())

        val state = CubeState(cubies)
        // Đưa về hướng cầm chuẩn để đo độ xoay / lật / hoán vị.
        val canonical = state.rotateWhole(frame.transpose())
        if (cornerTwist(canonical) % 3 != 0) errors += "Có một góc bị xoay sai hướng: khối thật không thể ở trạng thái này (có thể tô nhầm một góc)."
        if (edgeFlip(canonical) % 2 != 0) errors += "Có một cạnh bị lật ngược: khối thật không thể ở trạng thái này (có thể tô nhầm một cạnh)."
        if (permutationParity(canonical, Cubie.Kind.CORNER) != permutationParity(canonical, Cubie.Kind.EDGE)) {
            errors += "Hai viên bị đổi chỗ cho nhau: khối thật không thể ở trạng thái này (có thể tô nhầm hai viên)."
        }
        return if (errors.isEmpty()) Result.Valid(state) else Result.Invalid(errors)
    }

    /** Tổng độ xoay các góc (đo từ ô trên/dưới, theo chiều kim đồng hồ). Khối thật luôn chia hết cho 3. */
    internal fun cornerTwist(state: CubeState): Int = state.cubies.filter { it.kind == Cubie.Kind.CORNER }.sumOf { c ->
        val w = c.rot * Vec3(0, c.home.y, 0)
        val p = c.pos
        val yN = Vec3(0, p.y, 0)
        val xN = Vec3(p.x, 0, 0)
        val zN = Vec3(0, 0, p.z)
        // Thứ tự quanh góc nhìn từ ngoài vào; dùng chung một quy ước cho mọi góc là đủ để tổng bất biến.
        val det = yN.y * (xN.x * zN.z)
        val order = if (det > 0) listOf(yN, zN, xN) else listOf(yN, xN, zN)
        order.indexOf(w)
    }

    /** Số cạnh bị lật (theo quy ước ô trên/dưới, rồi ô trước/sau). Khối thật luôn chẵn. */
    internal fun edgeFlip(state: CubeState): Int = state.cubies.filter { it.kind == Cubie.Kind.EDGE }.count { c ->
        val ref = if (c.home.y != 0) Vec3(0, c.home.y, 0) else Vec3(0, 0, c.home.z)
        val w = c.rot * ref
        val refAxis = if (c.pos.y != 0) Axis.Y else Axis.Z
        w[refAxis] == 0
    }

    /** Tính chẵn lẻ của hoán vị các góc (hoặc cạnh). */
    internal fun permutationParity(state: CubeState, kind: Cubie.Kind): Int {
        val pieces = state.cubies.filter { it.kind == kind }
        val positions = pieces.map { it.pos }.sortedWith(compareBy({ it.x }, { it.y }, { it.z }))
        val index = positions.withIndex().associate { (i, p) -> p to i }
        val perm = IntArray(pieces.size)
        pieces.forEach { perm[index.getValue(it.pos)] = index.getValue(it.home) }
        val seen = BooleanArray(perm.size)
        var swaps = 0
        for (i in perm.indices) {
            var j = i
            var len = 0
            while (!seen[j]) { seen[j] = true; j = perm[j]; len++ }
            if (len > 0) swaps += len - 1
        }
        return swaps % 2
    }
}
