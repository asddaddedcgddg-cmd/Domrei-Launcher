package com.domrei.gameengine.controls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Metadata for a saved control layout profile displayed in launcher settings and the in-game sidebar. */
data class GameControlLayoutSummary(
    val id: String,
    val name: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Input binding action triggered by a placed virtual control button. */
enum class GameControlBindingType {
    KEY,
    MOUSE_LEFT,
    MOUSE_RIGHT,
    MOUSE_MIDDLE,
    MOUSE_SCROLL_UP,
    MOUSE_SCROLL_DOWN,
}

/** One input a virtual button sends: a keyboard key or a mouse button. */
data class GameControlBinding(
    val type: GameControlBindingType,
    val glfwKeyCode: Int,
) {
    /** A placeholder that keeps a slot's position but sends nothing. */
    val isUnbound: Boolean
        get() = type == GameControlBindingType.KEY && glfwKeyCode == 0
}

/** Placed touch button definition decoded from `<layoutId>.json`. */
data class GameControlButton(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Float = 56f,
    val heightDp: Float = 56f,
    val cornerRadiusPercent: Float = 40f,
    val opacity: Float = 0.72f,
    val bindingType: GameControlBindingType = GameControlBindingType.KEY,
    val glfwKeyCode: Int = 32,
    val isToggle: Boolean = false,
    /** Every input the button sends at once (e.g. W and a left click). */
    val bindings: List<GameControlBinding> = emptyList(),
) {
    /** The bindings that actually fire; unbound placeholders are skipped. */
    val effectiveBindings: List<GameControlBinding>
        get() = (bindings.ifEmpty { listOf(GameControlBinding(bindingType, glfwKeyCode)) })
            .filterNot { it.isUnbound }
}

/** Placed 4-way (+ optional center) D-Pad cluster decoded from `<layoutId>.json`. */
data class GameControlDPad(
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

/** Placed virtual analog thumbstick decoded from `<layoutId>.json`. */
data class GameControlJoystick(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 136f,
    val cornerRadiusPercent: Float = 100f,
    val opacity: Float = 0.72f,
    val deadzoneFraction: Float = 0.15f,
)

/** Decoded control layout document rendered inside `GameActivity`. */
data class GameControlLayoutDocument(
    val buttons: List<GameControlButton> = emptyList(),
    val dpads: List<GameControlDPad> = emptyList(),
    val joysticks: List<GameControlJoystick> = emptyList(),
)

/** Index snapshot persisted on disk so main UI and `:jvm` game processes stay in sync. */
data class GameControlLayoutIndex(
    val selectedLayoutId: String = "",
    val layouts: List<GameControlLayoutSummary> = emptyList(),
)

/** Pure JSON codec and geometry helpers shared across `:game-engine` unit tests and views. */
object GameControlsCodec {
    private val keyShortLabels = mapOf(
        0 to "None",
        32 to "Space",
        39 to "'",
        44 to ",",
        45 to "-",
        46 to ".",
        47 to "/",
        48 to "0",
        49 to "1", 50 to "2", 51 to "3", 52 to "4", 53 to "5",
        54 to "6", 55 to "7", 56 to "8", 57 to "9",
        59 to ";",
        61 to "=",
        65 to "A", 66 to "B", 67 to "C", 68 to "D", 69 to "E", 70 to "F", 71 to "G",
        72 to "H", 73 to "I", 74 to "J", 75 to "K", 76 to "L", 77 to "M", 78 to "N",
        79 to "O", 80 to "P", 81 to "Q", 82 to "R", 83 to "S", 84 to "T", 85 to "U",
        86 to "V", 87 to "W", 88 to "X", 89 to "Y", 90 to "Z",
        91 to "[", 92 to "\\", 93 to "]", 96 to "`",
        256 to "Esc", 257 to "Enter", 258 to "Tab", 259 to "Back", 260 to "Ins",
        261 to "Del", 262 to "→", 263 to "←", 264 to "↓", 265 to "↑", 266 to "PgUp",
        267 to "PgDn", 268 to "Home", 269 to "End", 280 to "Caps",
        290 to "F1", 291 to "F2", 292 to "F3", 293 to "F4", 294 to "F5", 295 to "F6",
        296 to "F7", 297 to "F8", 298 to "F9", 299 to "F10", 300 to "F11", 301 to "F12",
        340 to "LShift", 341 to "LCtrl", 342 to "LAlt", 343 to "LWin",
        344 to "RShift", 345 to "RCtrl", 346 to "RAlt", 347 to "RWin",
    )

    fun shortLabelForKeyCode(glfwKeyCode: Int): String =
        keyShortLabels[glfwKeyCode] ?: "#$glfwKeyCode"

    fun labelForBinding(type: GameControlBindingType, glfwKeyCode: Int): String = when (type) {
        GameControlBindingType.MOUSE_LEFT -> "LMB"
        GameControlBindingType.MOUSE_RIGHT -> "RMB"
        GameControlBindingType.MOUSE_MIDDLE -> "MMB"
        GameControlBindingType.MOUSE_SCROLL_UP -> "Wheel↑"
        GameControlBindingType.MOUSE_SCROLL_DOWN -> "Wheel↓"
        GameControlBindingType.KEY -> shortLabelForKeyCode(glfwKeyCode)
    }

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
    ): Pair<Float, Float> {
        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        return (xFraction.coerceIn(0f, 1f) * availX) to (yFraction.coerceIn(0f, 1f) * availY)
    }

    /**
     * Resolves the nearest D-Pad cell index by Euclidean center distance when an active drag moves
     * across inter-cell gaps or past outer edges so held movement keys do not drop mid-swipe.
     */
    fun findNearestBoxIndex(
        x: Float,
        y: Float,
        lefts: FloatArray,
        tops: FloatArray,
        rights: FloatArray,
        bottoms: FloatArray,
    ): Int {
        val count = minOf(lefts.size, tops.size, rights.size, bottoms.size)
        if (count == 0) return -1
        var bestIdx = -1
        var bestDistSq = Float.MAX_VALUE
        for (i in 0 until count) {
            val cx = (lefts[i] + rights[i]) * 0.5f
            val cy = (tops[i] + bottoms[i]) * 0.5f
            val dx = x - cx
            val dy = y - cy
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun decodeDocument(rawJson: String?): GameControlLayoutDocument {
        if (rawJson.isNullOrBlank()) return GameControlLayoutDocument()
        return runCatching {
            val root = JSONObject(rawJson)
            GameControlLayoutDocument(
                buttons = parseButtons(root.optJSONArray("buttons")),
                dpads = parseDPads(root.optJSONArray("dpads")),
                joysticks = parseJoysticks(root.optJSONArray("joysticks")),
            )
        }.getOrDefault(GameControlLayoutDocument())
    }

    fun decodeIndex(rawJson: String?): GameControlLayoutIndex? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val selectedId = root.optString("selectedLayoutId").trim()
            val array = root.optJSONArray("layouts") ?: JSONArray()
            val layouts = buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        GameControlLayoutSummary(
                            id = id,
                            name = name,
                            updatedAt = obj.optLong("updated_at", System.currentTimeMillis()),
                        ),
                    )
                }
            }
            GameControlLayoutIndex(selectedLayoutId = selectedId, layouts = layouts)
        }.getOrNull()
    }

    fun encodeIndex(index: GameControlLayoutIndex): String {
        val arr = JSONArray()
        index.layouts.forEach { layout ->
            arr.put(
                JSONObject()
                    .put("id", layout.id)
                    .put("name", layout.name)
                    .put("updated_at", layout.updatedAt),
            )
        }
        return JSONObject()
            .put("selectedLayoutId", index.selectedLayoutId)
            .put("layouts", arr)
            .toString()
    }

    fun sanitizeFileId(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    private fun parseButtons(array: JSONArray?): List<GameControlButton> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "btn_$i" }
                val label = obj.optString("label").trim().ifEmpty { "Btn" }
                val bindingName = obj.optString("bindingType")
                val legacyType = GameControlBindingType.entries.firstOrNull { it.name == bindingName }
                    ?: GameControlBindingType.KEY
                val legacyKey = obj.optInt("keyCode", 32)
                val parsedBindings = obj.optJSONArray("bindings")?.let { arr ->
                    buildList {
                        for (j in 0 until arr.length()) {
                            val b = arr.optJSONObject(j) ?: continue
                            val type = GameControlBindingType.entries
                                .firstOrNull { it.name == b.optString("type") }
                                ?: GameControlBindingType.KEY
                            val binding = GameControlBinding(type, b.optInt("keyCode", 32))
                            // Drop unbound placeholders: they only keep the editor's slot order.
                            if (!binding.isUnbound) add(binding)
                        }
                    }
                }.orEmpty()
                val bindingType = parsedBindings.firstOrNull()?.type ?: legacyType
                val glfwKeyCode = parsedBindings.firstOrNull()?.glfwKeyCode ?: legacyKey
                val widthDp = obj.optDouble("widthDp", 56.0).toFloat().coerceAtLeast(8f)
                val heightDp = obj.optDouble("heightDp", 56.0).toFloat().coerceAtLeast(8f)
                add(
                    GameControlButton(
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

    private fun parseDPads(array: JSONArray?): List<GameControlDPad> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "dpad_$i" }
                val sizeDp = obj.optDouble("sizeDp", 156.0).toFloat().coerceAtLeast(24f)
                val approxCellSizeDp = ((sizeDp - 6f) / 3f).coerceAtLeast(14f)
                add(
                    GameControlDPad(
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

    private fun parseJoysticks(array: JSONArray?): List<GameControlJoystick> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "joy_$i" }
                val sizeDp = obj.optDouble("sizeDp", 136.0).toFloat().coerceAtLeast(24f)
                add(
                    GameControlJoystick(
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

/**
 * Multi-process-safe reader/selector for saved control layouts in `:jvm` (`GameActivity`).
 * Prefers the shared `files/control_layouts/index.json` written by `ControlLayoutStore` and falls
 * back gracefully to `domrei_control_layouts` SharedPreferences or existing layout files.
 */
class GameControlsStore(private val layoutsDir: File) {

    constructor(context: Context) : this(File(context.applicationContext.filesDir, DIR_NAME))

    private val indexFile: File
        get() = File(layoutsDir, INDEX_FILE_NAME)

    fun loadIndex(context: Context? = null): GameControlLayoutIndex {
        val fileIndex = if (indexFile.isFile) {
            runCatching { GameControlsCodec.decodeIndex(indexFile.readText(Charsets.UTF_8)) }.getOrNull()
        } else {
            null
        }
        if (fileIndex != null && fileIndex.layouts.isNotEmpty()) {
            val validSelected = resolveValidSelectedId(fileIndex.selectedLayoutId, fileIndex.layouts)
            return fileIndex.copy(selectedLayoutId = validSelected)
        }

        // Fall back to legacy SharedPreferences when `index.json` hasn't been synced yet.
        val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs != null && prefs.contains(KEY_LAYOUTS)) {
            val legacyList = parseLegacyLayoutsJson(prefs.getString(KEY_LAYOUTS, null))
            val legacySelected = prefs.getString(KEY_SELECTED_LAYOUT, "").orEmpty()
            val resolved = GameControlLayoutIndex(
                selectedLayoutId = resolveValidSelectedId(legacySelected, legacyList),
                layouts = legacyList,
            )
            writeIndex(resolved)
            return resolved
        }

        // Fall back to any raw `<id>.json` files present on disk, or seed Default.
        val diskLayouts = layoutsDir.listFiles { f ->
            f.isFile && f.name.endsWith(".json") && f.name != INDEX_FILE_NAME
        }?.sortedBy { it.name }?.map { f ->
            val id = f.name.removeSuffix(".json")
            GameControlLayoutSummary(id = id, name = if (id == DEFAULT_LAYOUT_ID) DEFAULT_LAYOUT_NAME else id)
        }.orEmpty()

        val finalList = diskLayouts.ifEmpty {
            listOf(GameControlLayoutSummary(id = DEFAULT_LAYOUT_ID, name = DEFAULT_LAYOUT_NAME))
        }
        val index = GameControlLayoutIndex(
            selectedLayoutId = finalList.first().id,
            layouts = finalList,
        )
        writeIndex(index)
        return index
    }

    fun selectLayout(layoutId: String, context: Context? = null): GameControlLayoutIndex {
        val current = loadIndex(context)
        val nextSelected = resolveValidSelectedId(layoutId, current.layouts)
        val updated = current.copy(selectedLayoutId = nextSelected)
        writeIndex(updated)
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_SELECTED_LAYOUT, nextSelected)
            ?.apply()
        return updated
    }

    fun loadDocument(layoutId: String): GameControlLayoutDocument {
        if (layoutId.isBlank()) return GameControlLayoutDocument()
        val file = File(layoutsDir, "${GameControlsCodec.sanitizeFileId(layoutId)}.json")
        if (!file.isFile) return GameControlLayoutDocument()
        return runCatching {
            GameControlsCodec.decodeDocument(file.readText(Charsets.UTF_8))
        }.getOrDefault(GameControlLayoutDocument())
    }

    private fun writeIndex(index: GameControlLayoutIndex) {
        runCatching {
            if (!layoutsDir.exists()) layoutsDir.mkdirs()
            val tmp = File(layoutsDir, "$INDEX_FILE_NAME.tmp")
            tmp.writeText(GameControlsCodec.encodeIndex(index), Charsets.UTF_8)
            if (!tmp.renameTo(indexFile)) {
                indexFile.writeText(GameControlsCodec.encodeIndex(index), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private fun resolveValidSelectedId(
        candidateId: String,
        layouts: List<GameControlLayoutSummary>,
    ): String {
        if (layouts.isEmpty()) return ""
        return if (layouts.any { it.id == candidateId }) candidateId else layouts.first().id
    }

    private fun parseLegacyLayoutsJson(raw: String?): List<GameControlLayoutSummary> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        GameControlLayoutSummary(
                            id = id,
                            name = name,
                            updatedAt = obj.optLong("updated_at", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val DIR_NAME = "control_layouts"
        const val INDEX_FILE_NAME = "index.json"
        private const val PREFS_NAME = "domrei_control_layouts"
        private const val KEY_LAYOUTS = "layouts_json"
        private const val KEY_SELECTED_LAYOUT = "selected_layout_id"
        private const val DEFAULT_LAYOUT_ID = "layout_default"
        private const val DEFAULT_LAYOUT_NAME = "Default"
    }
}
