package com.domrei.launcher

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Input action type triggered by a placed virtual control button. */
enum class ControlBindingType {
    KEY,
    MOUSE_LEFT,
    MOUSE_RIGHT,
    MOUSE_MIDDLE,
    MOUSE_SCROLL_UP,
    MOUSE_SCROLL_DOWN,
}

/** Single selectable key or mouse action in the control property editor. */
@Immutable
data class ControlKeyOption(
    val shortLabel: String,
    val displayName: String,
    val bindingType: ControlBindingType,
    val glfwKeyCode: Int,
    /** Relative on-screen keyboard key width (1 = a normal letter key). */
    val widthUnits: Float = 1f,
)

/** One input a virtual button sends: a keyboard key or a mouse button. */
@Immutable
data class ControlBinding(
    val type: ControlBindingType,
    val glfwKeyCode: Int,
) {
    /**
     * A placeholder that keeps a mapping slot's position but sends nothing. Used so that a slot the
     * player configured stays in the column they clicked instead of sliding to the left.
     */
    val isUnbound: Boolean
        get() = type == ControlBindingType.KEY && glfwKeyCode == 0
}

/** Virtual touch button placed on the control layout editor canvas. */
@Immutable
data class ControlButtonElement(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Float = 56f,
    val heightDp: Float = 56f,
    val cornerRadiusPercent: Float = 40f,
    val opacity: Float = 0.72f,
    val bindingType: ControlBindingType = ControlBindingType.KEY,
    val glfwKeyCode: Int = 32,
    val isToggle: Boolean = false,
    /** Every input the button sends at once (e.g. W and a left click). */
    val bindings: List<ControlBinding> = emptyList(),
) {
    /**
     * The bindings that actually fire, in slot order. Unbound placeholders are skipped, and the
     * legacy single binding is used when [bindings] is empty.
     */
    val effectiveBindings: List<ControlBinding>
        get() = (bindings.ifEmpty { listOf(ControlBinding(bindingType, glfwKeyCode)) })
            .filterNot { it.isUnbound }
}

/** Virtual 4-way (+ optional center) D-Pad cluster placed on the editor canvas. */
@Immutable
data class ControlDPadElement(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 156f,
    val cornerRadiusPercent: Float = 40f,
    val opacity: Float = 0.72f,
    val upKeyCode: Int = 87,
    val downKeyCode: Int = 83,
    val leftKeyCode: Int = 65,
    val rightKeyCode: Int = 68,
    val centerKeyCode: Int = 340,
)

/** Virtual analog thumbstick placed on the control layout editor canvas. */
@Immutable
data class ControlJoystickElement(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 136f,
    val cornerRadiusPercent: Float = 100f,
    val opacity: Float = 0.72f,
    val deadzoneFraction: Float = 0.15f,
)

/** Complete editable control layout document stored inside `<layoutId>.json`. */
@Immutable
data class ControlLayoutDocument(
    val buttons: List<ControlButtonElement> = emptyList(),
    val dpads: List<ControlDPadElement> = emptyList(),
    val joysticks: List<ControlJoystickElement> = emptyList(),
)

/** Standard Minecraft GLFW keycodes and mouse bindings used by the launcher engine. */
object ControlKeyCatalog {
    private fun key(label: String, name: String, code: Int, widthUnits: Float = 1f) =
        ControlKeyOption(label, name, ControlBindingType.KEY, code, widthUnits)

    /**
     * A full keyboard, one inner list per row, laid out like a real keyboard. The editor draws it
     * as rows of keys so a player can find a key by where it sits.
     */
    val keyboardLayout: List<List<ControlKeyOption>> = listOf(
        // Function row: keys stretch a little so they line up above the number row.
        listOf(
            key("Esc", "Escape", 256, 1.15f), key("F1", "F1", 290, 1.15f), key("F2", "F2", 291, 1.15f),
            key("F3", "F3", 292, 1.15f), key("F4", "F4", 293, 1.15f), key("F5", "F5", 294, 1.15f),
            key("F6", "F6", 295, 1.15f), key("F7", "F7", 296, 1.15f), key("F8", "F8", 297, 1.15f),
            key("F9", "F9", 298, 1.15f), key("F10", "F10", 299, 1.15f), key("F11", "F11", 300, 1.15f),
            key("F12", "F12", 301, 1.15f),
        ),
        // Number row: 13 keys + a 2-unit Backspace = 15 units.
        listOf(
            key("`", "Grave", 96), key("1", "1", 49), key("2", "2", 50), key("3", "3", 51),
            key("4", "4", 52), key("5", "5", 53), key("6", "6", 54), key("7", "7", 55),
            key("8", "8", 56), key("9", "9", 57), key("0", "0", 48), key("-", "Minus", 45),
            key("=", "Equals", 61), key("⌫", "Backspace", 259, 2f),
        ),
        // Tab row: 1.5 + 12 + 1.5 = 15 units.
        listOf(
            key("Tab", "Tab", 258, 1.5f), key("Q", "Q", 81), key("W", "W", 87), key("E", "E", 69),
            key("R", "R", 82), key("T", "T", 84), key("Y", "Y", 89), key("U", "U", 85),
            key("I", "I", 73), key("O", "O", 79), key("P", "P", 80), key("[", "Bracket", 91),
            key("]", "Bracket", 93), key("\\", "Backslash", 92, 1.5f),
        ),
        // Caps row: 1.75 + 11 + 2.25 = 15 units.
        listOf(
            key("Caps", "Caps Lock", 280, 1.75f), key("A", "A", 65), key("S", "S", 83), key("D", "D", 68),
            key("F", "F", 70), key("G", "G", 71), key("H", "H", 72), key("J", "J", 74),
            key("K", "K", 75), key("L", "L", 76), key(";", "Semicolon", 59), key("'", "Apostrophe", 39),
            key("Enter", "Enter", 257, 2.25f),
        ),
        // Shift row: 2.25 + 10 + 2.75 = 15 units.
        listOf(
            key("Shift", "Left Shift (Sneak)", 340, 2.25f), key("Z", "Z", 90), key("X", "X", 88),
            key("C", "C", 67), key("V", "V", 86), key("B", "B", 66), key("N", "N", 78),
            key("M", "M", 77), key(",", "Comma", 44), key(".", "Period", 46), key("/", "Slash", 47),
            key("Shift", "Right Shift", 344, 2.75f),
        ),
        // Bottom row: Ctrl / Alt / wide Space / Alt / Ctrl. (No Windows key.)
        listOf(
            key("Ctrl", "Left Ctrl (Sprint)", 341, 1.5f), key("Alt", "Left Alt", 342, 1.5f),
            key("Space", "Space (Jump)", 32, 6f),
            key("Alt", "Right Alt", 346, 1.5f), key("Ctrl", "Right Ctrl", 345, 1.5f),
        ),
        listOf(
            key("←", "Left", 263), key("↑", "Up", 265), key("↓", "Down", 264), key("→", "Right", 262),
            key("Ins", "Insert", 260), key("Del", "Delete", 261), key("Home", "Home", 268),
            key("End", "End", 269), key("PgUp", "Page Up", 266), key("PgDn", "Page Down", 267),
        ),
    )

    val keyboardOptions: List<ControlKeyOption> = keyboardLayout.flatten()

    private val keyLabels: Map<Int, String> =
        keyboardLayout.flatten().associate { it.glfwKeyCode to it.shortLabel }

    /** Mouse actions: the three buttons and the two wheel directions. */
    val mouseOptions: List<ControlKeyOption> = listOf(
        ControlKeyOption("LMB", "Left Click", ControlBindingType.MOUSE_LEFT, 0),
        ControlKeyOption("RMB", "Right Click", ControlBindingType.MOUSE_RIGHT, 1),
        ControlKeyOption("MMB", "Middle Click", ControlBindingType.MOUSE_MIDDLE, 2),
        ControlKeyOption("Wheel↑", "Scroll Up", ControlBindingType.MOUSE_SCROLL_UP, 0),
        ControlKeyOption("Wheel↓", "Scroll Down", ControlBindingType.MOUSE_SCROLL_DOWN, 0),
    )

    val buttonBindingOptions: List<ControlKeyOption> = mouseOptions + keyboardOptions

    val dpadCenterOptions: List<ControlKeyOption> =
        listOf(ControlKeyOption("None", "None", ControlBindingType.KEY, 0)) + keyboardOptions

    fun shortLabelForKeyCode(glfwKeyCode: Int): String {
        if (glfwKeyCode == 0) return "None"
        return keyLabels[glfwKeyCode] ?: "#$glfwKeyCode"
    }

    fun labelForBinding(type: ControlBindingType, glfwKeyCode: Int): String = when (type) {
        ControlBindingType.MOUSE_LEFT -> "LMB"
        ControlBindingType.MOUSE_RIGHT -> "RMB"
        ControlBindingType.MOUSE_MIDDLE -> "MMB"
        ControlBindingType.MOUSE_SCROLL_UP -> "Wheel↑"
        ControlBindingType.MOUSE_SCROLL_DOWN -> "Wheel↓"
        ControlBindingType.KEY -> shortLabelForKeyCode(glfwKeyCode)
    }
}

/** Serializes and deserializes [ControlLayoutDocument] to and from layout JSON files. */
object ControlEditorCodec {
    private const val VERSION = 1

    fun decode(rawJson: String?): ControlLayoutDocument {
        if (rawJson.isNullOrBlank()) return ControlLayoutDocument()
        return runCatching {
            val root = JSONObject(rawJson)
            val buttons = parseButtons(root.optJSONArray("buttons"))
            val dpads = parseDPads(root.optJSONArray("dpads"))
            val joysticks = parseJoysticks(root.optJSONArray("joysticks"))
            ControlLayoutDocument(buttons = buttons, dpads = dpads, joysticks = joysticks)
        }.getOrDefault(ControlLayoutDocument())
    }

    fun encode(document: ControlLayoutDocument): String {
        val root = JSONObject().put("version", VERSION)
        val buttonsArr = JSONArray()
        document.buttons.forEach { btn ->
            val bindingsArr = JSONArray()
            // Persist the raw slot list (including unbound placeholders) so each slot keeps the
            // column the player configured it in.
            btn.bindings.ifEmpty { btn.effectiveBindings }.forEach { b ->
                bindingsArr.put(JSONObject().put("type", b.type.name).put("keyCode", b.glfwKeyCode))
            }
            val first = btn.effectiveBindings.firstOrNull()
                ?: ControlBinding(ControlBindingType.KEY, 0)
            buttonsArr.put(
                JSONObject()
                    .put("id", btn.id)
                    .put("label", btn.label)
                    .put("x", btn.xFraction.toDouble())
                    .put("y", btn.yFraction.toDouble())
                    .put("widthDp", btn.widthDp.toDouble())
                    .put("heightDp", btn.heightDp.toDouble())
                    .put("cornerRadiusPercent", btn.cornerRadiusPercent.toDouble())
                    .put("opacity", btn.opacity.toDouble())
                    // The first binding stays in the legacy fields so older readers still work.
                    .put("bindingType", first.type.name)
                    .put("keyCode", first.glfwKeyCode)
                    .put("bindings", bindingsArr)
                    .put("toggle", btn.isToggle),
            )
        }
        val dpadsArr = JSONArray()
        document.dpads.forEach { pad ->
            dpadsArr.put(
                JSONObject()
                    .put("id", pad.id)
                    .put("x", pad.xFraction.toDouble())
                    .put("y", pad.yFraction.toDouble())
                    .put("sizeDp", pad.sizeDp.toDouble())
                    .put("cornerRadiusPercent", pad.cornerRadiusPercent.toDouble())
                    .put("opacity", pad.opacity.toDouble())
                    .put("upKey", pad.upKeyCode)
                    .put("downKey", pad.downKeyCode)
                    .put("leftKey", pad.leftKeyCode)
                    .put("rightKey", pad.rightKeyCode)
                    .put("centerKey", pad.centerKeyCode),
            )
        }
        val joysticksArr = JSONArray()
        document.joysticks.forEach { joy ->
            joysticksArr.put(
                JSONObject()
                    .put("id", joy.id)
                    .put("x", joy.xFraction.toDouble())
                    .put("y", joy.yFraction.toDouble())
                    .put("sizeDp", joy.sizeDp.toDouble())
                    .put("cornerRadiusPercent", joy.cornerRadiusPercent.toDouble())
                    .put("opacity", joy.opacity.toDouble())
                    .put("deadzone", joy.deadzoneFraction.toDouble()),
            )
        }
        root.put("buttons", buttonsArr)
        root.put("dpads", dpadsArr)
        root.put("joysticks", joysticksArr)
        return root.toString(2) + "\n"
    }

    private fun parseButtons(array: JSONArray?): List<ControlButtonElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "btn_$i" }
                val label = obj.optString("label").trim().ifEmpty { "Btn" }
                val bindingName = obj.optString("bindingType")
                val legacyType = ControlBindingType.entries.firstOrNull { it.name == bindingName }
                    ?: ControlBindingType.KEY
                val legacyKey = obj.optInt("keyCode", 32)
                val parsedBindings = obj.optJSONArray("bindings")?.let { arr ->
                    buildList {
                        for (j in 0 until arr.length()) {
                            val b = arr.optJSONObject(j) ?: continue
                            val type = ControlBindingType.entries
                                .firstOrNull { it.name == b.optString("type") }
                                ?: ControlBindingType.KEY
                            add(ControlBinding(type, b.optInt("keyCode", 32)))
                        }
                    }
                }.orEmpty()
                val firstReal = parsedBindings.firstOrNull { !it.isUnbound }
                val bindingType = firstReal?.type ?: legacyType
                val glfwKeyCode = firstReal?.glfwKeyCode ?: legacyKey
                val widthDp = obj.optDouble("widthDp", 56.0).toFloat().coerceAtLeast(8f)
                val heightDp = obj.optDouble("heightDp", 56.0).toFloat().coerceAtLeast(8f)
                add(
                    ControlButtonElement(
                        id = id,
                        label = label,
                        xFraction = obj.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                        widthDp = widthDp,
                        heightDp = heightDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = minOf(widthDp, heightDp),
                            defaultPercent = 40f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        bindingType = bindingType,
                        glfwKeyCode = glfwKeyCode,
                        isToggle = obj.optBoolean("toggle", false),
                        bindings = parsedBindings,
                    ),
                )
            }
        }
    }

    private fun parseDPads(array: JSONArray?): List<ControlDPadElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "dpad_$i" }
                val sizeDp = obj.optDouble("sizeDp", 156.0).toFloat().coerceAtLeast(24f)
                val approxCellSizeDp = ((sizeDp - 6f) / 3f).coerceAtLeast(14f)
                add(
                    ControlDPadElement(
                        id = id,
                        xFraction = obj.optDouble("x", 0.14).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.72).toFloat().coerceIn(0f, 1f),
                        sizeDp = sizeDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = approxCellSizeDp,
                            defaultPercent = 40f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        upKeyCode = obj.optInt("upKey", 87),
                        downKeyCode = obj.optInt("downKey", 83),
                        leftKeyCode = obj.optInt("leftKey", 65),
                        rightKeyCode = obj.optInt("rightKey", 68),
                        centerKeyCode = obj.optInt("centerKey", 340),
                    ),
                )
            }
        }
    }

    private fun parseJoysticks(array: JSONArray?): List<ControlJoystickElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "joy_$i" }
                val sizeDp = obj.optDouble("sizeDp", 136.0).toFloat().coerceAtLeast(24f)
                add(
                    ControlJoystickElement(
                        id = id,
                        xFraction = obj.optDouble("x", 0.14).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.70).toFloat().coerceIn(0f, 1f),
                        sizeDp = sizeDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = sizeDp,
                            defaultPercent = 100f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        deadzoneFraction = obj.optDouble("deadzone", 0.15).toFloat().coerceIn(0f, 0.45f),
                    ),
                )
            }
        }
    }

    private fun decodeCornerPercent(
        obj: JSONObject,
        minSideDp: Float,
        defaultPercent: Float,
    ): Float {
        if (obj.has("cornerRadiusPercent")) {
            return obj.optDouble("cornerRadiusPercent", defaultPercent.toDouble())
                .toFloat()
                .coerceIn(0f, 100f)
        }
        if (obj.has("cornerRadiusDp")) {
            val legacyDp = obj.optDouble("cornerRadiusDp", 0.0).toFloat().coerceAtLeast(0f)
            val maxRadiusDp = (minSideDp * 0.5f).coerceAtLeast(1f)
            return ((legacyDp / maxRadiusDp) * 100f).coerceIn(0f, 100f)
        }
        return defaultPercent
    }
}

/** Resize drag mode applied when dragging an editor control resize handle. */
enum class ControlResizeAxis {
    WIDTH_ONLY,
    HEIGHT_ONLY,
    RESCALE,
}

/** Result of applying a resize drag while keeping the element's top-left corner anchored. */
@Immutable
data class ResizeResultPx(
    val widthPx: Float,
    val heightPx: Float,
    val xFraction: Float,
    val yFraction: Float,
)

/** Axis-aligned bounding rectangle of a placed control in editor canvas pixels. */
@Immutable
data class SnapBoundsPx(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val centerX: Float get() = left + width * 0.5f
    val centerY: Float get() = top + height * 0.5f
}

/** Result of snapping a dragged control's raw top-left position against sibling controls. */
@Immutable
data class SnapResult(
    val xFraction: Float,
    val yFraction: Float,
    val snapOffsetPx: Offset,
    val guideX: Float?,
    val guideY: Float?,
)

/** Pure viewport-normalized placement and drag math for placed controls on the editor canvas. */
object ControlEditorMath {
    /**
     * Converts a corner percentage (`0f..100f`, where `100%` yields half the shortest side for a
     * full pill or circle) into effective corner radius in dp.
     */
    fun cornerRadiusDpForPercent(
        widthDp: Float,
        heightDp: Float,
        cornerRadiusPercent: Float,
    ): Float {
        val maxRadiusDp = minOf(widthDp, heightDp).coerceAtLeast(0f) * 0.5f
        return maxRadiusDp * (cornerRadiusPercent.coerceIn(0f, 100f) / 100f)
    }

    fun computeTopLeftPx(
        xFraction: Float,
        yFraction: Float,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): Offset {
        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        return Offset(
            x = xFraction.coerceIn(0f, 1f) * availX,
            y = yFraction.coerceIn(0f, 1f) * availY,
        )
    }

    fun applyDragDeltaPx(
        xFraction: Float,
        yFraction: Float,
        deltaPx: Offset,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): Pair<Float, Float> {
        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        val cur = computeTopLeftPx(
            xFraction = xFraction,
            yFraction = yFraction,
            elementWidthPx = elementWidthPx,
            elementHeightPx = elementHeightPx,
            canvasWidthPx = canvasWidthPx,
            canvasHeightPx = canvasHeightPx,
        )
        val nextX = if (availX > 0f) ((cur.x + deltaPx.x) / availX).coerceIn(0f, 1f) else 0.5f
        val nextY = if (availY > 0f) ((cur.y + deltaPx.y) / availY).coerceIn(0f, 1f) else 0.5f
        return nextX to nextY
    }

    /**
     * Snaps a raw fractional position to the closest sibling edge, center, or spaced adjacent edge
     * along X and Y axes independently when within [snapDistancePx]. Returns normalized fractions,
     * pixel offset relative to raw position, and active alignment guide coordinates.
     */
    fun snapPosition(
        rawXFraction: Float,
        rawYFraction: Float,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
        otherBounds: List<SnapBoundsPx>,
        snapEnabled: Boolean,
        snapDistancePx: Float,
        snapSpacingPx: Float = 0f,
    ): SnapResult {
        val clampedRawX = rawXFraction.coerceIn(0f, 1f)
        val clampedRawY = rawYFraction.coerceIn(0f, 1f)
        if (!snapEnabled || snapDistancePx <= 0f || otherBounds.isEmpty()) {
            return SnapResult(
                xFraction = clampedRawX,
                yFraction = clampedRawY,
                snapOffsetPx = Offset.Zero,
                guideX = null,
                guideY = null,
            )
        }

        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        val rawLeft = clampedRawX * availX
        val rawTop = clampedRawY * availY
        val spacing = snapSpacingPx.coerceAtLeast(0f)

        val xSnap = findClosestAxisSnap(
            rawStart = rawLeft,
            elementSpan = elementWidthPx,
            maxStart = availX,
            threshold = snapDistancePx,
            spacing = spacing,
            otherBounds = otherBounds,
            horizontal = true,
        )
        val ySnap = findClosestAxisSnap(
            rawStart = rawTop,
            elementSpan = elementHeightPx,
            maxStart = availY,
            threshold = snapDistancePx,
            spacing = spacing,
            otherBounds = otherBounds,
            horizontal = false,
        )

        val snappedLeft = xSnap.snappedStart
        val snappedTop = ySnap.snappedStart
        return SnapResult(
            xFraction = if (availX > 0f) (snappedLeft / availX).coerceIn(0f, 1f) else clampedRawX,
            yFraction = if (availY > 0f) (snappedTop / availY).coerceIn(0f, 1f) else clampedRawY,
            snapOffsetPx = Offset(snappedLeft - rawLeft, snappedTop - rawTop),
            guideX = xSnap.guideCoord,
            guideY = ySnap.guideCoord,
        )
    }

    private data class AxisSnapResult(val snappedStart: Float, val guideCoord: Float?)

    private fun findClosestAxisSnap(
        rawStart: Float,
        elementSpan: Float,
        maxStart: Float,
        threshold: Float,
        spacing: Float,
        otherBounds: List<SnapBoundsPx>,
        horizontal: Boolean,
    ): AxisSnapResult {
        val rawEnd = rawStart + elementSpan
        val rawCenter = rawStart + elementSpan * 0.5f
        var bestAbsDelta = threshold
        var bestSnapped = rawStart
        var bestGuide: Float? = null

        fun considerCandidate(targetGuide: Float, rawAnchor: Float) {
            val delta = targetGuide - rawAnchor
            val candidateStart = (rawStart + delta).coerceIn(0f, maxStart)
            val actualDelta = abs(candidateStart - rawStart)
            val targetError = abs((candidateStart - rawStart) - delta)
            if (targetError <= 0.5f && actualDelta <= bestAbsDelta) {
                if (actualDelta < bestAbsDelta || bestGuide == null) {
                    bestAbsDelta = actualDelta
                    bestSnapped = candidateStart
                    bestGuide = targetGuide
                }
            }
        }

        for (i in otherBounds.indices) {
            val target = otherBounds[i]
            val tStart = if (horizontal) target.left else target.top
            val tEnd = if (horizontal) target.right else target.bottom
            val tCenter = if (horizontal) target.centerX else target.centerY
            considerCandidate(tCenter, rawCenter)
            considerCandidate(tStart, rawStart)
            considerCandidate(tEnd, rawEnd)
            considerCandidate(tEnd + spacing, rawStart)
            considerCandidate(tStart - spacing, rawEnd)
        }

        return AxisSnapResult(
            snappedStart = if (bestGuide != null) bestSnapped else rawStart,
            guideCoord = bestGuide,
        )
    }

    /**
     * Computes updated element width/height and top-left-anchored normalized fractions for a
     * resize handle drag along [axis] (`WIDTH_ONLY`, `HEIGHT_ONLY`, or aspect-preserving `RESCALE`).
     */
    fun applyResizePx(
        axis: ControlResizeAxis,
        startWidthPx: Float,
        startHeightPx: Float,
        fixedTopLeftPx: Offset,
        dragDeltaPx: Offset,
        minWidthPx: Float,
        minHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): ResizeResultPx {
        val safeStartW = startWidthPx.coerceAtLeast(minWidthPx)
        val safeStartH = startHeightPx.coerceAtLeast(minHeightPx)
        val (nextW, nextH) = when (axis) {
            ControlResizeAxis.WIDTH_ONLY -> {
                (safeStartW + dragDeltaPx.x).coerceAtLeast(minWidthPx) to safeStartH
            }
            ControlResizeAxis.HEIGHT_ONLY -> {
                safeStartW to (safeStartH + dragDeltaPx.y).coerceAtLeast(minHeightPx)
            }
            ControlResizeAxis.RESCALE -> {
                val scaleX = (safeStartW + dragDeltaPx.x) / safeStartW
                val scaleY = (safeStartH + dragDeltaPx.y) / safeStartH
                val minScale = maxOf(minWidthPx / safeStartW, minHeightPx / safeStartH)
                val scale = ((scaleX + scaleY) * 0.5f).coerceAtLeast(minScale)
                (safeStartW * scale) to (safeStartH * scale)
            }
        }
        val availX = (canvasWidthPx - nextW).coerceAtLeast(0f)
        val availY = (canvasHeightPx - nextH).coerceAtLeast(0f)
        val clampedLeft = fixedTopLeftPx.x.coerceIn(0f, availX)
        val clampedTop = fixedTopLeftPx.y.coerceIn(0f, availY)
        return ResizeResultPx(
            widthPx = nextW,
            heightPx = nextH,
            xFraction = if (availX > 0f) (clampedLeft / availX).coerceIn(0f, 1f) else 0.5f,
            yFraction = if (availY > 0f) (clampedTop / availY).coerceIn(0f, 1f) else 0.5f,
        )
    }

    fun createNewButton(existingButtons: List<ControlButtonElement>, idSeed: Long): ControlButtonElement {
        val stagger = existingButtons.size % 5
        val xFrac = (0.52f + stagger * 0.055f).coerceIn(0.15f, 0.85f)
        val yFrac = (0.45f + stagger * 0.06f).coerceIn(0.15f, 0.85f)
        return ControlButtonElement(
            id = "btn_${idSeed}_${existingButtons.size}",
            label = if (existingButtons.isEmpty()) "JUMP" else "KEY ${existingButtons.size + 1}",
            xFraction = xFrac,
            yFraction = yFrac,
            glfwKeyCode = 32,
        )
    }

    fun createNewDPad(existingDPads: List<ControlDPadElement>, idSeed: Long): ControlDPadElement {
        val stagger = existingDPads.size % 4
        val xFrac = (0.08f + stagger * 0.06f).coerceIn(0.04f, 0.70f)
        val yFrac = (0.72f - stagger * 0.08f).coerceIn(0.15f, 0.90f)
        return ControlDPadElement(
            id = "dpad_${idSeed}_${existingDPads.size}",
            xFraction = xFrac,
            yFraction = yFrac,
        )
    }

    fun createNewJoystick(existingJoysticks: List<ControlJoystickElement>, idSeed: Long): ControlJoystickElement {
        val stagger = existingJoysticks.size % 4
        val xFrac = (0.14f + stagger * 0.06f).coerceIn(0.04f, 0.75f)
        val yFrac = (0.68f - stagger * 0.08f).coerceIn(0.15f, 0.90f)
        return ControlJoystickElement(
            id = "joy_${idSeed}_${existingJoysticks.size}",
            xFraction = xFrac,
            yFraction = yFrac,
        )
    }

    /**
     * Clones the element matching [targetId] inside [document] with a slightly staggered offset
     * so the duplicate sits visibly next to the source. Returns the updated document + new ID.
     */
    fun cloneElement(
        document: ControlLayoutDocument,
        targetId: String,
        idSeed: Long,
    ): Pair<ControlLayoutDocument, String?> {
        fun nextOffset(frac: Float, delta: Float): Float =
            if (frac + delta <= 1f) frac + delta else (frac - delta).coerceIn(0f, 1f)

        document.buttons.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "btn_${idSeed}_${document.buttons.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.05f),
                yFraction = nextOffset(src.yFraction, 0.05f),
            )
            return document.copy(buttons = document.buttons + clone) to newId
        }
        document.dpads.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "dpad_${idSeed}_${document.dpads.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.06f),
                yFraction = nextOffset(src.yFraction, 0.06f),
            )
            return document.copy(dpads = document.dpads + clone) to newId
        }
        document.joysticks.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "joy_${idSeed}_${document.joysticks.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.06f),
                yFraction = nextOffset(src.yFraction, 0.06f),
            )
            return document.copy(joysticks = document.joysticks + clone) to newId
        }
        return document to null
    }
}
