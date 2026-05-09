import kotlin.test.*

class GameLogicTest {

    private val cfg = GameConfig(cols = 7, rows = 6, winLength = 4)

    // ── Gravity ──────────────────────────────────────────────────────────────

    @Test
    fun gravity_firstPieceDropsToBottomRow() {
        val state = GameState.initial(cfg)
        val next = GameEngine.dropPiece(state, 3)!!
        assertEquals(Cell.ONE, next.board[5][3])
        for (r in 0..4) assertEquals(Cell.EMPTY, next.board[r][3])
    }

    @Test
    fun gravity_secondPieceStacksAboveFirst() {
        var s = GameState.initial(cfg)
        s = GameEngine.dropPiece(s, 0)!! // P1 -> row 5
        s = GameEngine.dropPiece(s, 0)!! // P2 -> row 4
        assertEquals(Cell.ONE, s.board[5][0])
        assertEquals(Cell.TWO, s.board[4][0])
    }

    @Test
    fun fullColumn_returnsNull() {
        val small = GameConfig(cols = 7, rows = 3, winLength = 10)
        var s = GameState.initial(small)
        s = GameEngine.dropPiece(s, 0)!! // P1 row 2
        s = GameEngine.dropPiece(s, 0)!! // P2 row 1
        s = GameEngine.dropPiece(s, 0)!! // P1 row 0 — column full
        assertNull(GameEngine.dropPiece(s, 0))
    }

    // ── Turn alternation ─────────────────────────────────────────────────────

    @Test
    fun turns_alternateCorrectly() {
        var s = GameState.initial(cfg)
        assertEquals(Player.ONE, s.currentPlayer)
        s = GameEngine.dropPiece(s, 0)!!
        assertEquals(Player.TWO, s.currentPlayer)
        s = GameEngine.dropPiece(s, 1)!!
        assertEquals(Player.ONE, s.currentPlayer)
    }

    // ── Win detection (direct) ───────────────────────────────────────────────

    @Test
    fun detectWin_horizontal() {
        val board = List(6) { r -> List(7) { c ->
            if (r == 5 && c in 0..3) Cell.ONE else Cell.EMPTY
        }}
        val win = GameEngine.detectWin(board, 5, 3, 4)
        assertNotNull(win)
        assertEquals(Player.ONE, win!!.player)
        assertEquals(4, win.cells.size)
        assertTrue(win.cells.containsAll(listOf(5 to 0, 5 to 1, 5 to 2, 5 to 3)))
    }

    @Test
    fun detectWin_vertical() {
        val board = List(6) { r -> List(7) { c ->
            if (c == 2 && r in 2..5) Cell.TWO else Cell.EMPTY
        }}
        val win = GameEngine.detectWin(board, 5, 2, 4)
        assertNotNull(win)
        assertEquals(Player.TWO, win!!.player)
    }

    @Test
    fun detectWin_diagonalDownRight() {
        // (2,0),(3,1),(4,2),(5,3) — r - c == 2
        val board = List(6) { r -> List(7) { c ->
            if (r - c == 2 && c in 0..3) Cell.ONE else Cell.EMPTY
        }}
        val win = GameEngine.detectWin(board, 5, 3, 4)
        assertNotNull(win)
        assertEquals(Player.ONE, win!!.player)
        assertEquals(4, win.cells.size)
    }

    @Test
    fun detectWin_diagonalDownLeft() {
        // (2,6),(3,5),(4,4),(5,3) — r + c == 8
        val board = List(6) { r -> List(7) { c ->
            if (r + c == 8 && c in 3..6) Cell.TWO else Cell.EMPTY
        }}
        val win = GameEngine.detectWin(board, 5, 3, 4)
        assertNotNull(win)
        assertEquals(Player.TWO, win!!.player)
        assertEquals(4, win.cells.size)
    }

    @Test
    fun detectWin_noneForThreeInRow() {
        val board = List(6) { r -> List(7) { c ->
            if (r == 5 && c in 0..2) Cell.ONE else Cell.EMPTY
        }}
        assertNull(GameEngine.detectWin(board, 5, 2, 4))
    }

    @Test
    fun detectWin_emptyCell_returnsNull() {
        val board = List(6) { List(7) { Cell.EMPTY } }
        assertNull(GameEngine.detectWin(board, 0, 0, 4))
    }

    // ── Win via dropPiece ─────────────────────────────────────────────────────

    @Test
    fun dropPiece_horizontalWin() {
        var s = GameState.initial(cfg)
        // P1 drops cols 0,1,2,3 interleaved with P2 at col 6
        for (p1col in 0..2) {
            s = GameEngine.dropPiece(s, p1col)!!  // P1
            s = GameEngine.dropPiece(s, 6)!!       // P2
        }
        s = GameEngine.dropPiece(s, 3)!!           // P1 wins
        assertNotNull(s.winInfo)
        assertEquals(Player.ONE, s.winInfo!!.player)
        assertTrue(s.isOver)
    }

    @Test
    fun dropPiece_verticalWin() {
        var s = GameState.initial(cfg)
        repeat(3) {
            s = GameEngine.dropPiece(s, 0)!! // P1
            s = GameEngine.dropPiece(s, 1)!! // P2
        }
        s = GameEngine.dropPiece(s, 0)!! // P1 - 4th in column 0
        assertNotNull(s.winInfo)
        assertEquals(Player.ONE, s.winInfo!!.player)
    }

    @Test
    fun dropPiece_noMovesAfterWin() {
        var s = GameState.initial(cfg)
        repeat(3) {
            s = GameEngine.dropPiece(s, 0)!!
            s = GameEngine.dropPiece(s, 1)!!
        }
        s = GameEngine.dropPiece(s, 0)!! // P1 wins
        val after = GameEngine.dropPiece(s, 2)
        assertNull(after)
    }

    // ── Draw detection ────────────────────────────────────────────────────────

    @Test
    fun draw_whenBoardFullWithNoWinner() {
        // 2×2 board, win=5 (unreachable) — every drop fills without winning
        val small = GameConfig(cols = 2, rows = 2, winLength = 5)
        var s = GameState.initial(small)
        s = GameEngine.dropPiece(s, 0)!! // P1 (1,0)
        s = GameEngine.dropPiece(s, 1)!! // P2 (1,1)
        s = GameEngine.dropPiece(s, 0)!! // P1 (0,0)
        s = GameEngine.dropPiece(s, 1)!! // P2 (0,1) — board full
        assertTrue(s.isDraw)
        assertNull(s.winInfo)
        assertTrue(s.isOver)
    }

    // ── Custom config ─────────────────────────────────────────────────────────

    @Test
    fun customWinLength_5inRow() {
        val cfg5 = GameConfig(cols = 10, rows = 6, winLength = 5)
        val board = MutableList(6) { MutableList(10) { Cell.EMPTY } }
        // Place 4 in a row — should NOT win
        for (c in 0..3) board[5][c] = Cell.ONE
        val b4 = board.map { it.toList() }
        assertNull(GameEngine.detectWin(b4, 5, 3, 5))
        // Add 5th
        board[5][4] = Cell.ONE
        val b5 = board.map { it.toList() }
        assertNotNull(GameEngine.detectWin(b5, 5, 4, 5))
    }

    // ── Serialization round-trip ──────────────────────────────────────────────

    @Test
    fun serialization_roundTripPreservesState() {
        var s = GameState.initial(cfg)
        s = GameEngine.dropPiece(s, 3)!!
        s = GameEngine.dropPiece(s, 4)!!
        val encoded = s.serialize()
        val restored = deserializeGameState(encoded)
        assertNotNull(restored)
        assertEquals(s.board, restored!!.board)
        assertEquals(s.currentPlayer, restored.currentPlayer)
        assertEquals(s.isDraw, restored.isDraw)
    }

    @Test
    fun serialization_corruptStringReturnsNull() {
        assertNull(deserializeGameState("garbage"))
        assertNull(deserializeGameState(""))
    }

    @Test
    fun serialization_winInfoPreserved() {
        var s = GameState.initial(cfg)
        repeat(3) {
            s = GameEngine.dropPiece(s, 0)!!
            s = GameEngine.dropPiece(s, 1)!!
        }
        s = GameEngine.dropPiece(s, 0)!! // P1 wins
        val restored = deserializeGameState(s.serialize())
        assertNotNull(restored?.winInfo)
        assertEquals(Player.ONE, restored!!.winInfo!!.player)
    }
}
