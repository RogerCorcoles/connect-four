enum class Player { ONE, TWO }
enum class Cell { EMPTY, ONE, TWO }

data class GameConfig(val cols: Int = 7, val rows: Int = 6, val winLength: Int = 4)

data class WinInfo(val player: Player, val cells: Set<Pair<Int, Int>>)

data class GameState(
    val config: GameConfig,
    val board: List<List<Cell>>,
    val currentPlayer: Player,
    val winInfo: WinInfo?,
    val isDraw: Boolean,
    val lastDrop: Pair<Int, Int>? = null
) {
    val isOver: Boolean get() = winInfo != null || isDraw

    companion object {
        fun initial(config: GameConfig) = GameState(
            config = config,
            board = List(config.rows) { List(config.cols) { Cell.EMPTY } },
            currentPlayer = Player.ONE,
            winInfo = null,
            isDraw = false
        )
    }
}

object GameEngine {
    fun dropPiece(state: GameState, col: Int): GameState? {
        if (state.isOver || col !in 0 until state.config.cols) return null
        val row = findDropRow(state.board, col) ?: return null

        val piece = if (state.currentPlayer == Player.ONE) Cell.ONE else Cell.TWO
        val newBoard = state.board.mapIndexed { r, rowList ->
            if (r == row) rowList.mapIndexed { c, v -> if (c == col) piece else v } else rowList
        }

        val winInfo = detectWin(newBoard, row, col, state.config.winLength)
        val isDraw = winInfo == null && isBoardFull(newBoard)
        val nextPlayer = if (state.currentPlayer == Player.ONE) Player.TWO else Player.ONE

        return state.copy(
            board = newBoard,
            currentPlayer = if (winInfo != null || isDraw) state.currentPlayer else nextPlayer,
            winInfo = winInfo,
            isDraw = isDraw,
            lastDrop = row to col
        )
    }

    private fun findDropRow(board: List<List<Cell>>, col: Int): Int? =
        board.indices.lastOrNull { board[it][col] == Cell.EMPTY }

    fun detectWin(board: List<List<Cell>>, row: Int, col: Int, winLength: Int): WinInfo? {
        val cell = board[row][col]
        if (cell == Cell.EMPTY) return null
        val player = if (cell == Cell.ONE) Player.ONE else Player.TWO
        for ((dr, dc) in listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
            val line = buildLine(board, row, col, dr, dc)
            if (line.size >= winLength) return WinInfo(player, line.toSet())
        }
        return null
    }

    private fun buildLine(board: List<List<Cell>>, row: Int, col: Int, dr: Int, dc: Int): List<Pair<Int, Int>> {
        val rows = board.size; val cols = board[0].size; val target = board[row][col]
        val line = mutableListOf(row to col)
        for (sign in listOf(1, -1)) {
            var r = row + dr * sign; var c = col + dc * sign
            while (r in 0 until rows && c in 0 until cols && board[r][c] == target) {
                line += r to c; r += dr * sign; c += dc * sign
            }
        }
        return line
    }

    fun isBoardFull(board: List<List<Cell>>): Boolean = board.first().all { it != Cell.EMPTY }
}

fun GameState.serialize(): String {
    val flat = board.flatten().joinToString(",") {
        when (it) { Cell.ONE -> "1"; Cell.TWO -> "2"; else -> "0" }
    }
    val winP = winInfo?.player?.name ?: ""
    val winC = winInfo?.cells?.flatMap { listOf(it.first, it.second) }?.joinToString(",") ?: ""
    return "${config.cols},${config.rows},${config.winLength}|$flat|${currentPlayer.name}|$winP|$winC|${if (isDraw) 1 else 0}"
}

fun deserializeGameState(s: String): GameState? {
    return try {
        val p = s.split("|")
        if (p.size < 6) return null
        val cp = p[0].split(",")
        val config = GameConfig(cp[0].toInt(), cp[1].toInt(), cp[2].toInt())
        val flat = p[1].split(",").map { when (it) { "1" -> Cell.ONE; "2" -> Cell.TWO; else -> Cell.EMPTY } }
        val board = List(config.rows) { r -> List(config.cols) { c -> flat[r * config.cols + c] } }
        val cur = Player.valueOf(p[2])
        val winP = p[3].takeIf { it.isNotEmpty() }
        val winCFlat = p[4].split(",").filter { it.isNotEmpty() }.map { it.toInt() }
        val winCells = if (winP != null && winCFlat.size >= 2) winCFlat.chunked(2).map { it[0] to it[1] }.toSet() else null
        val winInfo = winP?.let { WinInfo(Player.valueOf(it), winCells ?: emptySet()) }
        GameState(config, board, cur, winInfo, p[5] == "1")
    } catch (e: Exception) { null }
}
