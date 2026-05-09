import androidx.compose.runtime.*
import kotlinx.browser.localStorage
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*
import org.jetbrains.compose.web.renderComposable

fun main() {
    renderComposable(rootElementId = "root") {
        ConnectFourApp()
    }
}

@Composable
fun ConnectFourApp() {
    var gameState by remember { mutableStateOf(loadSavedState() ?: GameState.initial(GameConfig())) }
    var showConfig by remember { mutableStateOf(false) }

    if (showConfig) {
        ConfigScreen(
            currentConfig = gameState.config,
            onStart = { config ->
                gameState = GameState.initial(config)
                clearSaved()
                showConfig = false
            },
            onCancel = { showConfig = false }
        )
    } else {
        GameScreen(
            gameState = gameState,
            onDrop = { col ->
                GameEngine.dropPiece(gameState, col)?.also { newState ->
                    gameState = newState
                    saveState(newState)
                }
            },
            onNewGame = {
                gameState = GameState.initial(gameState.config)
                clearSaved()
            },
            onConfig = { showConfig = true }
        )
    }
}

@Composable
fun GameScreen(gameState: GameState, onDrop: (Int) -> Unit, onNewGame: () -> Unit, onConfig: () -> Unit) {
    Div(attrs = { classes("game-container") }) {
        H1(attrs = { classes("game-title") }) { Text("Connect ${gameState.config.winLength}") }
        StatusBar(gameState)
        Board(gameState, onDrop)
        GameControls(onNewGame, onConfig)
    }
}

@Composable
fun StatusBar(gameState: GameState) {
    Div(attrs = { classes("status-bar") }) {
        when {
            gameState.winInfo != null -> {
                val (name, cls) = playerLabel(gameState.winInfo.player)
                Div(attrs = { classes("status-text", "win-message") }) {
                    Span(attrs = { classes("player-dot", cls) })
                    Text(" $name wins!")
                }
            }
            gameState.isDraw ->
                Div(attrs = { classes("status-text", "draw-message") }) { Text("It's a draw!") }
            else -> {
                val (name, cls) = playerLabel(gameState.currentPlayer)
                Div(attrs = { classes("status-text") }) {
                    Span(attrs = { classes("player-dot", cls) })
                    Text(" $name's turn")
                }
            }
        }
    }
}

@Composable
fun Board(gameState: GameState, onDrop: (Int) -> Unit) {
    val config = gameState.config
    val dim = maxOf(config.cols, config.rows)
    val cellSize = "clamp(28px, calc((min(95vw, 80vh) - 100px) / $dim), 64px)"
    val lastDrop = gameState.lastDrop
    Div(attrs = { classes("board-scroll") }) {
        Div(attrs = { classes("board"); style { property("--cell-size", cellSize) } }) {
            for (col in 0 until config.cols) {
                val full = gameState.board[0][col] != Cell.EMPTY
                val isDropCol = lastDrop?.second == col
                val dropRow = lastDrop?.first ?: 0
                // Duration scales with fall distance so the piece moves at a consistent speed.
                val fallDur = "${0.12 + dropRow * 0.06}s"
                Div(attrs = {
                    classes("column")
                    if (!gameState.isOver && !full) {
                        classes("column-active")
                        onClick { onDrop(col) }
                    }
                    if (isDropCol) {
                        style {
                            property("--fall-rows", dropRow.toString())
                            property("--fall-dur", fallDur)
                        }
                    }
                }) {
                    Div(attrs = { classes("col-indicator") })
                    // Overlay piece that travels the full column height, positioned
                    // outside every cell so overflow:hidden on cells doesn't clip it.
                    if (isDropCol) {
                        val droppedCell = gameState.board[dropRow][col]
                        if (droppedCell != Cell.EMPTY) {
                            // Alternate between two identical keyframe names so the browser
                            // always sees an animation-name change on consecutive drops in the
                            // same column (same DOM element is reused; without this the
                            // animation would not restart).
                            val animName = if ((dropRow + col) % 2 == 0) "fall-col-a" else "fall-col-b"
                            Div(attrs = {
                                classes(
                                    "falling-overlay",
                                    if (droppedCell == Cell.ONE) "piece-one" else "piece-two"
                                )
                                style { property("animation-name", animName) }
                            })
                        }
                    }
                    for (row in 0 until config.rows) {
                        val cell = gameState.board[row][col]
                        val isWinner = gameState.winInfo?.cells?.contains(row to col) == true
                        // Hide the real piece while the overlay travels — but not if this
                        // cell is a winner: piece-hidden and piece-winner share animation-*
                        // properties and conflict, keeping the piece transparent forever.
                        // Winning pieces are revealed when the overlay fades naturally.
                        val isFalling = isDropCol && row == dropRow && !isWinner
                        BoardCell(cell, isWinner, isFalling)
                    }
                }
            }
        }
    }
}

@Composable
fun BoardCell(cell: Cell, isWinner: Boolean, isLastDrop: Boolean) {
    Div(attrs = { classes("cell") }) {
        if (cell != Cell.EMPTY) {
            Div(attrs = {
                classes("piece")
                classes(if (cell == Cell.ONE) "piece-one" else "piece-two")
                if (isWinner) classes("piece-winner")
                // Hidden while the column overlay is in flight; revealed via animation-delay.
                if (isLastDrop) classes("piece-hidden")
            })
        }
    }
}

@Composable
fun ConfigScreen(currentConfig: GameConfig, onStart: (GameConfig) -> Unit, onCancel: () -> Unit) {
    var cols by remember { mutableStateOf(currentConfig.cols) }
    var rows by remember { mutableStateOf(currentConfig.rows) }
    var win by remember { mutableStateOf(currentConfig.winLength) }

    Div(attrs = { classes("config-overlay") }) {
        Div(attrs = { classes("config-panel") }) {
            H2 { Text("Game Settings") }
            ConfigRow("Columns (4–20)", cols, 4, 20) { cols = it }
            ConfigRow("Rows (4–20)", rows, 4, 20) { rows = it }
            ConfigRow("Connect (3–10)", win, 3, 10) { win = it }
            P(attrs = { classes("config-hint") }) {
                Text("Connect will be capped at min(cols, rows)")
            }
            Div(attrs = { classes("config-buttons") }) {
                Button(attrs = {
                    classes("btn", "btn-primary")
                    onClick { onStart(GameConfig(cols, rows, win.coerceAtMost(minOf(cols, rows)))) }
                }) { Text("Start Game") }
                Button(attrs = {
                    classes("btn", "btn-secondary")
                    onClick { onCancel() }
                }) { Text("Cancel") }
            }
        }
    }
}

@Composable
fun ConfigRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Div(attrs = { classes("config-row") }) {
        Span(attrs = { classes("config-label") }) { Text(label) }
        Input(type = InputType.Number, attrs = {
            classes("config-input")
            value(value.toDouble())
            attr("min", min.toString())
            attr("max", max.toString())
            onInput { e ->
                val v = e.value ?: return@onInput
                onChange(v.toInt().coerceIn(min, max))
            }
        })
    }
}

@Composable
fun GameControls(onNewGame: () -> Unit, onConfig: () -> Unit) {
    Div(attrs = { classes("controls") }) {
        Button(attrs = { classes("btn", "btn-primary"); onClick { onNewGame() } }) { Text("New Game") }
        Button(attrs = { classes("btn", "btn-secondary"); onClick { onConfig() } }) { Text("Settings") }
    }
}

private fun playerLabel(player: Player) = when (player) {
    Player.ONE -> "Player 1" to "p1"
    Player.TWO -> "Player 2" to "p2"
}

private const val SAVE_KEY = "connectFour_v1"
private fun saveState(s: GameState) = localStorage.setItem(SAVE_KEY, s.serialize())
private fun loadSavedState() = localStorage.getItem(SAVE_KEY)?.let { deserializeGameState(it) }
private fun clearSaved() = localStorage.removeItem(SAVE_KEY)
