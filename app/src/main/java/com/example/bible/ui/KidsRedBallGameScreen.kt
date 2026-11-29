package com.example.bible.ui

import android.content.res.Configuration
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bible.data.KidsGames
import com.example.bible.games.skins.RedBallSkinBitmaps
import com.example.bible.games.skins.RedBallSkinCache
import com.example.bible.games.skins.RedBallSkinId
import com.example.bible.games.skins.RedBallSkinSettings
import com.example.bible.games.skins.RedBallSkinSlot
import com.example.bible.games.skins.RedBallSkins
import com.example.bible.games.KidsGameAudio
import com.example.bible.games.KidsSfx
import com.example.bible.games.PrefsCampaignMemory
import com.example.bible.games.RedBallCampaign
import com.example.bible.games.RedBallCampaignLevel
import com.example.bible.games.RedBallCampaignProgress
import com.example.bible.games.RedBallCampaignRun
import com.example.bible.games.medalStars
import com.example.bible.games.RedBallDraft
import com.example.bible.games.RedBallLevelMeta
import com.example.bible.games.RedBallLevelStore
import com.example.bible.games.RedBallPiece
import com.example.bible.games.RedBallPieceKind
import com.example.bible.games.RedBallPortal
import com.example.bible.games.RedBallPortalRole
import com.example.bible.games.RedBallScene
import com.example.bible.games.RedBallSceneKind
import com.example.bible.games.HUD_HEART_FADE_MS
import com.example.bible.games.RedBallSim
import com.example.bible.games.allowedPortalTargetIds
import com.example.bible.games.hudHeartPop
import com.example.bible.games.hudHeartsAfterLoss
import com.example.bible.games.visibleHudHeartCount
import com.example.bible.games.familyScenes
import com.example.bible.ui.theme.OutlinedTextField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RedBallPage { MENU, LEVELS, CAMPAIGN, EDITOR, PLAY }

/** Телефон в альбомной ориентации: высота около 360 dp, обычное меню не влезает. */
@Composable
private fun redBallPhoneLandscape(): Boolean {
    val config = LocalConfiguration.current
    return config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenHeightDp <= 480
}

private class PlayRequest(
    val scene: RedBallScene,
    val test: Boolean,
    val familyRoot: String,
    val backToEditor: Boolean,
    val campaign: RedBallCampaignLevel? = null,
)

@Composable
fun KidsRedBallGameScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RedBallLevelStore(context.applicationContext) }
    val skinSettings = remember { RedBallSkinSettings(context.applicationContext) }
    var skinId by remember { mutableStateOf(skinSettings.current()) }
    val skin = remember(skinId) { RedBallSkinCache.load(context.applicationContext, skinId) }
    fun pickSkin(id: RedBallSkinId) {
        skinId = id
        skinSettings.save(id)
    }
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(RedBallPage.MENU) }
    var draft by remember { mutableStateOf(RedBallDraft.fresh()) }
    var savedPieces by remember { mutableStateOf(draft.pieces) }
    var savedName by remember { mutableStateOf(draft.name) }
    var fromList by remember { mutableStateOf(false) }
    val undo = remember { ArrayDeque<List<RedBallPiece>>() }
    var tool by remember { mutableStateOf(RedBallTool.GROUND) }
    var camX by remember { mutableStateOf(0f) }
    var camY by remember { mutableStateOf(0f) }
    var play by remember { mutableStateOf<PlayRequest?>(null) }
    var listRev by remember { mutableIntStateOf(0) }
    var warning by remember { mutableStateOf<String?>(null) }
    var familyOpen by remember { mutableStateOf(false) }
    var campaignRev by remember { mutableIntStateOf(0) }
    val campaignProgress = remember { RedBallCampaignProgress(PrefsCampaignMemory(context.applicationContext)) }
    val campaignRun = remember { RedBallCampaignRun(campaignProgress) }
    val savedLevels by produceState<List<RedBallLevelMeta>?>(null, listRev, store) {
        value = withContext(Dispatchers.IO) { store.listAll() }
    }
    val destinations = remember(savedLevels, draft.id, draft.sceneKind, draft.parentId) {
        val catalog = savedLevels.orEmpty()
        val root = draft.familyRootId()
        buildList {
            add(RedBallDestination(draft.id, "Эта сцена"))
            if (root != draft.id) {
                val parent = catalog.firstOrNull { it.id == root }
                add(RedBallDestination(root, parent?.name?.ifBlank { "Главная" } ?: "Главная"))
            }
            catalog.filter { it.sceneKind == RedBallSceneKind.NESTED && it.parentId == root && it.id != draft.id }
                .sortedBy { it.name }
                .forEach { level ->
                    add(RedBallDestination(level.id, "↳ ${level.name.ifBlank { "Без имени" }}"))
                }
            add(RedBallDestination(RedBallScene.BUILTIN_ID, "Горка"))
            catalog.filter { it.sceneKind == RedBallSceneKind.MAIN && it.id != draft.id && it.id != root }
                .sortedByDescending { it.updatedAt }
                .forEach { level ->
                    add(RedBallDestination(level.id, level.name.ifBlank { "Без имени" }))
                }
        }
    }
    val portalCaution by produceState<String?>(
        null,
        draft.pieces,
        draft.id,
        draft.sceneKind,
        draft.parentId,
        listRev,
    ) {
        val snapshot = draft
        value = withContext(Dispatchers.IO) {
            val catalog = store.listAll()
            val known = allowedPortalTargetIds(snapshot.id, snapshot.sceneKind, snapshot.parentId, catalog)
            val root = snapshot.familyRootId()
            val familyNames = catalog
                .filter { meta ->
                    meta.id != snapshot.id &&
                        (meta.id == root || (meta.sceneKind == RedBallSceneKind.NESTED && meta.parentId == root))
                }
                .flatMap { meta -> store.load(meta.id)?.portalNames().orEmpty() }
                .toSet()
            snapshot.portalWarning(known, linkedExitNames(store, snapshot), familyNames)
        }
    }
    val familyRootNow = draft.familyRootId()
    val reservedPortalNames by produceState(emptySet<String>(), familyRootNow, draft.id, listRev) {
        val selfId = draft.id
        val root = familyRootNow
        value = withContext(Dispatchers.IO) {
            store.listAll()
                .filter { meta ->
                    meta.id != selfId &&
                        (meta.id == root || (meta.sceneKind == RedBallSceneKind.NESTED && meta.parentId == root))
                }
                .flatMap { meta -> store.load(meta.id)?.portalNames().orEmpty() }
                .toSet()
        }
    }
    val familyCaption = if (draft.sceneKind == RedBallSceneKind.NESTED) {
        val parentName = savedLevels?.firstOrNull { it.id == draft.parentId }?.name ?: "главную"
        "Вложенная сцена · внутри «$parentName»"
    } else {
        "Главная сцена"
    }
    val nestedCount = savedLevels.orEmpty().count { meta ->
        meta.sceneKind == RedBallSceneKind.NESTED && meta.parentId == familyRootNow
    }

    fun cleanName(raw: String) = raw.trim().ifBlank { "Без имени" }.take(32)
    fun dirty() = draft.pieces != savedPieces || cleanName(draft.name) != cleanName(savedName)

    fun persist(showToast: Boolean): Boolean {
        return try {
            val stamped = draft.copy(name = cleanName(draft.name), updatedAt = System.currentTimeMillis())
            store.save(stamped)
            draft = stamped
            savedPieces = stamped.pieces
            savedName = stamped.name
            fromList = true
            listRev++
            if (showToast) {
                Toast.makeText(context, "Уровень сохранён", Toast.LENGTH_SHORT).show()
            }
            true
        } catch (_: Exception) {
            Toast.makeText(context, "Не получилось сохранить", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openDraft(next: RedBallDraft, listed: Boolean) {
        draft = next
        savedPieces = next.pieces
        savedName = next.name
        fromList = listed
        undo.clear()
        tool = RedBallTool.GROUND
        camX = 0f
        camY = 0f
        warning = null
        page = RedBallPage.EDITOR
    }

    fun closeEditor() {
        familyOpen = false
        if (dirty() && !persist(showToast = true)) return
        if (draft.sceneKind == RedBallSceneKind.NESTED && draft.parentId.isNotBlank()) {
            val parentId = draft.parentId
            scope.launch {
                val parent = withContext(Dispatchers.IO) { store.load(parentId) }
                if (parent != null) openDraft(parent, listed = true) else page = RedBallPage.LEVELS
            }
            return
        }
        page = if (fromList) RedBallPage.LEVELS else RedBallPage.MENU
    }

    fun beginPlay(scene: RedBallScene, test: Boolean, backToEditor: Boolean = test) {
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                val catalog = store.listAll()
                val meta = catalog.firstOrNull { it.id == scene.id }
                val root = meta?.familyRootId() ?: scene.id
                val known = allowedPortalTargetIds(
                    scene.id,
                    meta?.sceneKind ?: RedBallSceneKind.MAIN,
                    meta?.parentId.orEmpty(),
                    catalog,
                )
                val campaignLinks = scene.portals.map { it.linkId }.filter { RedBallCampaign.isCampaignId(it) }.toSet()
                PlayRequest(scene.withKnownPortals(known + campaignLinks), test, root, backToEditor)
            }
            play = prepared
            page = RedBallPage.PLAY
        }
    }

    fun showCampaign(level: RedBallCampaignLevel) {
        if (!campaignProgress.isUnlocked(level.index)) return
        skinId = level.skin
        val links = level.scene.portals.map { it.linkId }.filter { RedBallCampaign.isCampaignId(it) }.toSet()
        play = PlayRequest(
            scene = level.scene.withKnownPortals(links + setOf(level.scene.id)),
            test = false,
            familyRoot = level.scene.id,
            backToEditor = false,
            campaign = level,
        )
        page = RedBallPage.PLAY
    }

    fun beginCampaign(level: RedBallCampaignLevel) {
        if (!campaignRun.begin(level.index)) return
        showCampaign(level)
    }

    fun leavePlay() {
        val current = play
        if (current?.campaign != null) {
            skinId = skinSettings.current()
            campaignRev++
        }
        page = when {
            current?.test == true || current?.backToEditor == true -> RedBallPage.EDITOR
            current?.campaign != null -> RedBallPage.CAMPAIGN
            current?.scene?.builtin == false -> RedBallPage.LEVELS
            else -> RedBallPage.MENU
        }
    }

    fun onCampaignMoved() {
        when (campaignRun.phase) {
            RedBallCampaignRun.Phase.INTRO -> {
                val next = RedBallCampaign.byIndex(campaignRun.index) ?: return
                showCampaign(next)
            }
            RedBallCampaignRun.Phase.SELECT -> leavePlay()
            else -> Unit
        }
    }

    fun createNested() {
        scope.launch {
            val root = draft.familyRootId()
            val parentMissing = withContext(Dispatchers.IO) { store.load(root) == null }
            if ((parentMissing || dirty()) && !persist(showToast = false)) return@launch
            val parentId = draft.familyRootId()
            val child = withContext(Dispatchers.IO) {
                val names = store.listAll().filter { it.parentId == parentId }.map { it.name }.toSet()
                var n = 1
                var name = "Вложенная $n"
                while (name in names) {
                    n++
                    name = "Вложенная $n"
                }
                RedBallDraft.freshNested(parentId, name).copy(updatedAt = System.currentTimeMillis()).also { store.save(it) }
            }
            listRev++
            openDraft(child, listed = true)
            familyOpen = false
        }
    }

    fun openFamilyScene(id: String) {
        if (id == draft.id) {
            familyOpen = false
            return
        }
        scope.launch {
            if (dirty() && !persist(showToast = false)) return@launch
            val loaded = withContext(Dispatchers.IO) { store.load(id) }
            if (loaded == null) {
                Toast.makeText(context, "Сцена не открылась", Toast.LENGTH_SHORT).show()
                listRev++
                return@launch
            }
            openDraft(loaded, listed = true)
            familyOpen = false
        }
    }

    fun playFamilyScene(id: String) {
        scope.launch {
            if (dirty() && !persist(showToast = false)) return@launch
            val loaded = if (id == draft.id) draft else withContext(Dispatchers.IO) { store.load(id) }
            if (loaded == null) {
                Toast.makeText(context, "Сцена не открылась", Toast.LENGTH_SHORT).show()
                listRev++
                return@launch
            }
            val reason = loaded.playBlockReason()
            if (reason != null) {
                Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                return@launch
            }
            familyOpen = false
            beginPlay(loaded.toScene(), test = false, backToEditor = true)
        }
    }

    KidsGameMusic(com.example.bible.games.KidsMusicTrack.GAMES)
    BackHandler {
        when {
            page == RedBallPage.EDITOR && familyOpen -> familyOpen = false
            page == RedBallPage.MENU -> onBack()
            page == RedBallPage.CAMPAIGN -> page = RedBallPage.MENU
            page == RedBallPage.LEVELS -> page = RedBallPage.MENU
            page == RedBallPage.EDITOR -> closeEditor()
            page == RedBallPage.PLAY -> leavePlay()
        }
    }

    when (page) {
        RedBallPage.MENU -> RedBallMenu(
            onBack = onBack,
            onCampaign = { page = RedBallPage.CAMPAIGN },
            onPlayBuiltin = { beginPlay(RedBallScene.builtin(), test = false) },
            onMyLevels = { page = RedBallPage.LEVELS },
            onCreate = { openDraft(RedBallDraft.fresh(), listed = false) },
            skinId = skinId,
            skin = skin,
            onSkin = ::pickSkin,
        )
        RedBallPage.LEVELS -> RedBallLevelList(
            store = store,
            revision = listRev,
            onBack = { page = RedBallPage.MENU },
            onPlay = { id ->
                scope.launch {
                    val loaded = withContext(Dispatchers.IO) { store.load(id) }
                    if (loaded == null) {
                        Toast.makeText(context, "Уровень не открылся", Toast.LENGTH_SHORT).show()
                        listRev++
                        return@launch
                    }
                    val reason = loaded.playBlockReason()
                    if (reason != null) {
                        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    beginPlay(loaded.toScene(), test = false)
                }
            },
            onEdit = { id ->
                scope.launch {
                    val loaded = withContext(Dispatchers.IO) { store.load(id) }
                    if (loaded == null) {
                        Toast.makeText(context, "Уровень не открылся", Toast.LENGTH_SHORT).show()
                        listRev++
                    } else {
                        openDraft(loaded, listed = true)
                    }
                }
            },
            onChanged = { listRev++ },
        )
        RedBallPage.CAMPAIGN -> RedBallCampaignSelect(
            progress = campaignProgress,
            revision = campaignRev,
            onBack = { page = RedBallPage.MENU },
            onPlay = { level -> beginCampaign(level) },
        )
        RedBallPage.EDITOR -> Box(Modifier.fillMaxSize()) {
            KidsRedBallEditor(
                draft = draft,
                tool = tool,
                onTool = { tool = it },
                camX = camX,
                onCamX = { camX = it },
                camY = camY,
                onCamY = { camY = it },
                canUndo = undo.isNotEmpty(),
                onUndo = {
                    val prev = undo.removeLastOrNull() ?: return@KidsRedBallEditor
                    draft = draft.copy(pieces = prev)
                    warning = null
                },
                onDraft = { draft = it },
                onCommit = { updated, snapshot ->
                    if (snapshot != null && snapshot != updated.pieces) {
                        undo.addLast(snapshot)
                        while (undo.size > 40) undo.removeFirst()
                    }
                    draft = updated
                    warning = null
                },
                warning = warning,
                caution = portalCaution,
                destinations = destinations,
                catalogReady = savedLevels != null,
                familyCaption = familyCaption,
                nestedCount = nestedCount,
                reservedPortalNames = reservedPortalNames,
                store = store,
                onManageScenes = { familyOpen = true },
                onBack = { closeEditor() },
                skinId = skinId,
                skin = skin,
                onSkin = ::pickSkin,
                onTest = {
                    val reason = draft.playBlockReason()
                    if (reason != null) {
                        warning = reason
                        return@KidsRedBallEditor
                    }
                    if (dirty() && !persist(showToast = false)) return@KidsRedBallEditor
                    beginPlay(draft.toScene(), test = true)
                },
                onSave = { persist(showToast = true) },
            )
            if (familyOpen) {
                RedBallFamilySheet(
                    store = store,
                    revision = listRev,
                    currentId = draft.id,
                    currentName = draft.name,
                    rootId = draft.familyRootId(),
                    onClose = { familyOpen = false },
                    onOpen = { id -> openFamilyScene(id) },
                    onPlay = { id -> playFamilyScene(id) },
                    onCreate = { createNested() },
                    onChanged = { listRev++ },
                    onRenamedCurrent = { name ->
                        draft = draft.copy(name = name)
                        savedName = name
                    },
                    onDeletedCurrent = {
                        familyOpen = false
                        val parentId = draft.parentId
                        scope.launch {
                            val parent = withContext(Dispatchers.IO) { store.load(parentId) }
                            if (parent != null) openDraft(parent, listed = true) else page = RedBallPage.LEVELS
                        }
                    },
                )
            }
        }
        RedBallPage.PLAY -> {
            val request = play
            if (request != null) {
                RedBallPlay(
                    scene = request.scene,
                    testMode = request.test,
                    familyRoot = request.familyRoot,
                    store = store,
                    skin = skin,
                    skinId = skinId,
                    onSkin = ::pickSkin,
                    onExit = { leavePlay() },
                    campaign = request.campaign,
                    progress = campaignProgress,
                    campaignRun = if (request.campaign != null) campaignRun else null,
                    onCampaignMoved = { onCampaignMoved() },
                )
            }
        }
    }
}

@Composable
private fun RedBallMenu(
    onBack: () -> Unit,
    onCampaign: () -> Unit,
    onPlayBuiltin: () -> Unit,
    onMyLevels: () -> Unit,
    onCreate: () -> Unit,
    skinId: RedBallSkinId,
    skin: RedBallSkinBitmaps?,
    onSkin: (RedBallSkinId) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF7EC8F5)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val backdrop = skin
            if (backdrop != null) drawSpriteSky(0f, 1f, 0f, backdrop) else drawFairySky(0f, 1f)
        }
        val compact = redBallPhoneLandscape()
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = if (compact) 4.dp else 8.dp),
        ) {
            val titleColor = skinId.menuTitleColor()
            val halo = skinId.skyHalo()
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Box {
                        if (halo != null) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = Color(skinId.menuHalo),
                                modifier = Modifier.offset(x = 0.dp, y = 1.dp),
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = titleColor)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Красный мяч",
                        fontWeight = FontWeight.Black,
                        fontSize = if (compact) 22.sp else 34.sp,
                        color = titleColor,
                        style = LocalTextStyle.current.withSkyHalo(halo),
                    )
                    Text(
                        "Кати мяч до двери, шагни в портал или собери свою горку.",
                        color = skinId.menuSubtitleColor(),
                        fontSize = if (compact) 13.sp else 16.sp,
                        maxLines = if (compact) 1 else Int.MAX_VALUE,
                        style = LocalTextStyle.current.withSkyHalo(halo),
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
            RedBallSkinPicker(skinId, onSkin, labelColor = titleColor, labelHalo = halo)
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            if (compact) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuCard(
                        "Сказка",
                        "Десять уровней, следующий сразу",
                        Color(0xFF7C3AED),
                        onCampaign,
                        Modifier.weight(1f),
                        compact = true,
                    )
                    MenuCard(
                        "Играть",
                        "Готовая горка",
                        Color(0xFFDC2626),
                        onPlayBuiltin,
                        Modifier.weight(1f),
                        compact = true,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuCard(
                        "Мои уровни",
                        "Сыграть или поправить",
                        Color(0xFFC2410C),
                        onMyLevels,
                        Modifier.weight(1f),
                        compact = true,
                    )
                    MenuCard(
                        "Создать",
                        "Земля, горки, портал",
                        Color(0xFF15803D),
                        onCreate,
                        Modifier.weight(1f),
                        compact = true,
                    )
                }
            } else {
                MenuCard("Сказка", "Десять длинных уровней. У флага сразу следующий", Color(0xFF7C3AED), onCampaign)
                Spacer(Modifier.height(12.dp))
                MenuCard("Играть", "Готовая горка: ящик, пружина и дверь", Color(0xFFDC2626), onPlayBuiltin)
                Spacer(Modifier.height(12.dp))
                MenuCard("Мои уровни", "Главные сцены: сыграть, поправить или открыть вложенные", Color(0xFFC2410C), onMyLevels)
                Spacer(Modifier.height(12.dp))
                MenuCard("Создать уровень", "Земля, горки, ящики, шипы, дверь и портал", Color(0xFF15803D), onCreate)
            }
        }
    }
}

@Composable
private fun MenuCard(
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    compact: Boolean = false,
) {
    Column(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(if (compact) 18.dp else 28.dp))
            .background(color)
            .kidsPressable(onClick = onClick)
            .padding(
                horizontal = if (compact) 12.dp else 20.dp,
                vertical = if (compact) 8.dp else 18.dp,
            ),
    ) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 16.sp else 24.sp,
        )
        Text(
            subtitle,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = if (compact) 12.sp else 15.sp,
            lineHeight = if (compact) 15.sp else 19.sp,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RedBallLevelList(
    store: RedBallLevelStore,
    revision: Int,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onEdit: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val catalog by produceState(emptyList<RedBallLevelMeta>(), revision, store) {
        value = withContext(Dispatchers.IO) { store.listAll() }
    }
    val levels = catalog.filter { it.sceneKind == RedBallSceneKind.MAIN }
    var rename by remember { mutableStateOf<RedBallLevelMeta?>(null) }
    var renameText by remember { mutableStateOf("") }
    var remove by remember { mutableStateOf<RedBallLevelMeta?>(null) }
    val scope = rememberCoroutineScope()
    val compact = redBallPhoneLandscape()

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF7ED)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color(0xFF7C2D12))
                }
                Text(
                    "Мои уровни",
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 20.sp else 26.sp,
                    color = Color(0xFF7C2D12),
                )
            }
            Text(
                if (compact) {
                    "Главные сцены. Вложенные — кнопка «Сцены»."
                } else {
                    "Здесь только главные сцены. Вложенные открываются кнопкой «Сцены» внутри редактора."
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = if (compact) 0.dp else 4.dp),
                color = Color(0xFF9A3412),
                fontSize = if (compact) 12.sp else 14.sp,
                maxLines = if (compact) 1 else Int.MAX_VALUE,
            )
            if (levels.isEmpty()) {
                Text(
                    "Пока пусто. Нажми «Создать уровень» и собери свою горку.",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    color = Color(0xFF9A3412),
                    fontSize = 16.sp,
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
            ) {
                items(levels, key = { it.id }) { level ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (compact) 16.dp else 24.dp))
                            .background(Color.White)
                            .padding(if (compact) 10.dp else 16.dp),
                    ) {
                        Text(
                            level.name,
                            fontWeight = FontWeight.Black,
                            fontSize = if (compact) 16.sp else 20.sp,
                            color = Color(0xFF7C2D12),
                        )
                        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LevelChip("Играть", Color(0xFF15803D)) { onPlay(level.id) }
                            LevelChip("Править", Color(0xFFC2410C)) { onEdit(level.id) }
                            LevelChip("Имя", Color(0xFFB45309)) {
                                rename = level
                                renameText = level.name
                            }
                            LevelChip("Удалить", Color(0xFFBE123C)) { remove = level }
                        }
                    }
                }
            }
        }
    }
    val renaming = rename
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Новое имя", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(32) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = renaming.id
                    val name = renameText
                    rename = null
                    scope.launch {
                        withContext(Dispatchers.IO) { store.rename(id, name) }
                        onChanged()
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Отмена") } },
        )
    }
    val removing = remove
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { remove = null },
            title = { Text("Удалить уровень?", fontWeight = FontWeight.Black) },
            text = {
                val kids = catalog.count { it.sceneKind == RedBallSceneKind.NESTED && it.parentId == removing.id }
                val line = if (kids > 0) {
                    "«${removing.name}» и вложенные сцены ($kids) пропадут с этого телефона."
                } else {
                    "«${removing.name}» пропадёт с этого телефона."
                }
                Text(line)
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = removing.id
                    remove = null
                    scope.launch {
                        withContext(Dispatchers.IO) { store.delete(id) }
                        onChanged()
                    }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { remove = null }) { Text("Оставить") } },
        )
    }
}

private fun campaignClearLine(level: RedBallCampaignLevel, stars: Int, total: Int): String {
    val medal = medalStars(stars, total)
    val marks = "★".repeat(medal) + "☆".repeat(3 - medal)
    val next = if (level.index < RedBallCampaign.COUNT) {
        " Следующий откроется сам."
    } else {
        " Квадратный король побеждён."
    }
    val count = if (total > 0) "$stars из $total · " else ""
    return "Звёзды: $count$marks.$next"
}

private fun campaignStars(progress: RedBallCampaignProgress, index: Int): String {
    val shown = if (progress.isCleared(index)) progress.bestStars(index) else 0
    return "★".repeat(shown.coerceIn(0, 3)) + "☆".repeat(3 - shown.coerceIn(0, 3))
}

@Composable
private fun RedBallCampaignSelect(
    progress: RedBallCampaignProgress,
    revision: Int,
    onBack: () -> Unit,
    onPlay: (RedBallCampaignLevel) -> Unit,
) {
    val levels = RedBallCampaign.levels
    val compact = redBallPhoneLandscape()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF7ED)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color(0xFF7C2D12))
                }
                Text(
                    "Сказка",
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 20.sp else 26.sp,
                    color = Color(0xFF7C2D12),
                )
            }
            Text(
                if (compact) {
                    "Холмы, лес, пустыня и вода — по порядку."
                } else {
                    "Квадраты квадратят мир. Холмы, лес, пустыня и вода — по порядку."
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = if (compact) 0.dp else 4.dp),
                color = Color(0xFF9A3412),
                fontSize = if (compact) 12.sp else 14.sp,
                maxLines = 1,
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            ) {
                items(levels, key = { "${revision}:${it.id}" }) { level ->
                    val open = progress.isUnlocked(level.index)
                    val cleared = progress.isCleared(level.index)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (open) Color.White else Color(0xFFE7E5E4))
                            .then(
                                if (open) {
                                    Modifier.kidsPressable(onClick = { onPlay(level) })
                                } else {
                                    Modifier
                                },
                            )
                            .padding(if (compact) 10.dp else 16.dp),
                    ) {
                        Text(
                            if (open) "${level.index}. ${level.title}" else "Уровень ${level.index}",
                            fontWeight = FontWeight.Black,
                            fontSize = if (compact) 16.sp else 20.sp,
                            color = if (open) Color(0xFF7C2D12) else Color(0xFF78716C),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when {
                                !open -> "Закрыто. Сначала дойди до флага раньше."
                                cleared -> "${level.chapter} · ${campaignStars(progress, level.index)}"
                                else -> "${level.chapter} · ${campaignStars(progress, level.index)} · новый"
                            },
                            color = if (open) Color(0xFF9A3412) else Color(0xFFA8A29E),
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .kidsPressable(onClick = onClick)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RedBallFamilySheet(
    store: RedBallLevelStore,
    revision: Int,
    currentId: String,
    currentName: String,
    rootId: String,
    onClose: () -> Unit,
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    onCreate: () -> Unit,
    onChanged: () -> Unit,
    onRenamedCurrent: (String) -> Unit,
    onDeletedCurrent: () -> Unit,
) {
    val catalog by produceState(emptyList<RedBallLevelMeta>(), revision, store, rootId) {
        value = withContext(Dispatchers.IO) { store.listAll() }
    }
    val scenes = buildList {
        val stored = familyScenes(rootId, catalog)
        if (stored.none { it.id == rootId }) {
            add(
                RedBallLevelMeta(
                    id = rootId,
                    name = if (currentId == rootId) currentName.ifBlank { "Эта сцена" } else "Главная",
                    updatedAt = 0L,
                    sceneKind = RedBallSceneKind.MAIN,
                ),
            )
        }
        addAll(stored.sortedWith(compareBy<RedBallLevelMeta>({ it.sceneKind != RedBallSceneKind.MAIN }, { it.name })))
    }
    var rename by remember { mutableStateOf<RedBallLevelMeta?>(null) }
    var renameText by remember { mutableStateOf("") }
    var remove by remember { mutableStateOf<RedBallLevelMeta?>(null) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF7ED))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color(0xFF7C2D12))
                }
                Text("Сцены семьи", fontWeight = FontWeight.Black, fontSize = 26.sp, color = Color(0xFF7C2D12))
            }
            Text(
                "Главная видна в общем списке. Вложенные — только здесь. Портал внутри семьи может вести в них, в главную и в другие главные сцены.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                color = Color(0xFF9A3412),
                fontSize = 14.sp,
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(scenes, key = { it.id }) { scene ->
                    val here = scene.id == currentId
                    val nested = scene.sceneKind == RedBallSceneKind.NESTED
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                            .padding(16.dp),
                    ) {
                        Text(scene.name, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF7C2D12))
                        Text(
                            (if (nested) "Вложенная" else "Главная") + if (here) " · сейчас" else "",
                            color = Color(0xFF9A3412),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!here) {
                                LevelChip("Открыть", Color(0xFFC2410C)) { onOpen(scene.id) }
                            } else {
                                LevelChip("Здесь", Color(0xFF9A3412)) { onClose() }
                            }
                            LevelChip("Играть", Color(0xFF15803D)) { onPlay(scene.id) }
                            LevelChip("Имя", Color(0xFFB45309)) {
                                rename = scene
                                renameText = scene.name
                            }
                            if (nested) LevelChip("Удалить", Color(0xFFBE123C)) { remove = scene }
                        }
                    }
                }
            }
            Box(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF6D28D9))
                    .kidsPressable(onClick = onCreate)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Новая вложенная", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
            }
        }
    }
    val renaming = rename
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Новое имя", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(32) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = renaming.id
                    val name = renameText.trim().ifBlank { "Без имени" }.take(32)
                    rename = null
                    scope.launch {
                        withContext(Dispatchers.IO) { store.rename(id, name) }
                        if (id == currentId) onRenamedCurrent(name)
                        onChanged()
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Отмена") } },
        )
    }
    val removing = remove
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { remove = null },
            title = { Text("Удалить вложенную сцену?", fontWeight = FontWeight.Black) },
            text = { Text("«${removing.name}» пропадёт. Главная сцена останется.") },
            confirmButton = {
                TextButton(onClick = {
                    val id = removing.id
                    remove = null
                    scope.launch {
                        withContext(Dispatchers.IO) { store.delete(id) }
                        onChanged()
                        if (id == currentId) onDeletedCurrent()
                    }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { remove = null }) { Text("Оставить") } },
        )
    }
}

private data class PortalArrival(
    val scene: RedBallScene,
    val x: Float,
    val y: Float,
    val token: Long,
    val familyRoot: String,
)

private fun resolveTravel(
    store: RedBallLevelStore,
    portal: RedBallPortal,
    sourceSceneId: String,
    sourceRoot: String,
): PortalArrival? {
    if (portal.role != RedBallPortalRole.ENTRY || portal.linkId.isBlank()) return null
    val campaignScene = RedBallCampaign.sceneByLink(portal.linkId)
    if (campaignScene != null) {
        val (x, y) = portal.arrivalIn(campaignScene, null)
        return PortalArrival(campaignScene, x, y, System.nanoTime(), campaignScene.id)
    }
    val catalog = store.listAll()
    val sourceKind = if (sourceRoot == sourceSceneId) RedBallSceneKind.MAIN else RedBallSceneKind.NESTED
    val sourceParent = if (sourceKind == RedBallSceneKind.NESTED) sourceRoot else ""
    val allowed = allowedPortalTargetIds(sourceSceneId, sourceKind, sourceParent, catalog)
    if (portal.linkId !in allowed) return null
    val draft: RedBallDraft?
    val loaded = if (portal.linkId == RedBallScene.BUILTIN_ID) {
        draft = null
        RedBallScene.builtin()
    } else {
        val found = store.load(portal.linkId) ?: return null
        draft = found
        found.toScene()
    }
    val destMeta = catalog.firstOrNull { it.id == portal.linkId }
    val destRoot = destMeta?.familyRootId() ?: portal.linkId
    val destAllowed = allowedPortalTargetIds(
        loaded.id,
        destMeta?.sceneKind ?: RedBallSceneKind.MAIN,
        destMeta?.parentId.orEmpty(),
        catalog,
    )
    val ready = loaded.withKnownPortals(destAllowed)
    val (x, y) = portal.arrivalIn(ready, draft)
    return PortalArrival(ready, x, y, System.nanoTime(), destRoot)
}

private fun linkedExitNames(store: RedBallLevelStore, draft: RedBallDraft): Map<String, Set<String>> {
    val exits = mutableMapOf<String, Set<String>>()
    for (piece in draft.pieces) {
        if (piece.kind != RedBallPieceKind.PORTAL) continue
        if (piece.role != RedBallPortalRole.ENTRY || piece.exitId.isBlank() || piece.linkId.isBlank()) continue
        if (piece.linkId in exits) continue
        val names = when {
            piece.linkId == RedBallScene.BUILTIN_ID -> emptySet()
            piece.linkId == draft.id -> draft.exitPortalNames()
            else -> store.load(piece.linkId)?.exitPortalNames().orEmpty()
        }
        exits[piece.linkId] = names
    }
    return exits
}

@Composable
private fun RedBallPlay(
    scene: RedBallScene,
    testMode: Boolean,
    familyRoot: String,
    store: RedBallLevelStore,
    skin: RedBallSkinBitmaps?,
    skinId: RedBallSkinId,
    onSkin: (RedBallSkinId) -> Unit,
    onExit: () -> Unit,
    campaign: RedBallCampaignLevel? = null,
    progress: RedBallCampaignProgress? = null,
    campaignRun: RedBallCampaignRun? = null,
    onCampaignMoved: () -> Unit = {},
) {
    val context = LocalContext.current
    var arrival by remember { mutableStateOf<PortalArrival?>(null) }
    var travel by remember { mutableStateOf<RedBallPortal?>(null) }
    var rootId by remember(scene) { mutableStateOf(familyRoot) }
    val fade = remember { Animatable(0f) }
    val zoom = remember { Animatable(1f) }
    val shown = arrival?.scene ?: scene
    val sim = remember(shown, arrival?.token) {
        val spot = arrival
        if (spot == null) RedBallSim(shown) else RedBallSim(spot.scene).also { it.arrive(spot.x, spot.y) }
    }
    val held = remember { intArrayOf(0, 0, 0) }
    val upHold = remember { intArrayOf(0, 0) }
    val waterWorld = skinId == RedBallSkinId.WATER_WORLD
    sim.freeSwim = waterWorld
    val paused = remember(sim) { mutableStateOf(false) }
    var introOn by remember(sim) { mutableStateOf(!campaign?.intro.isNullOrBlank()) }
    val clearHanded = remember(sim) { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    // sim.hearts — обычное поле. Строка сердец читает снимок, иначе не перерисовывается.
    var hudHearts by remember(sim) { mutableIntStateOf(sim.hearts) }
    androidx.compose.runtime.LaunchedEffect(sim) {
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L && !paused.value && !introOn) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    val move = (held[1] - held[0]).toFloat()
                    sim.step(dt, move, held[2].toFloat())
                }
                last = now
                val lives = sim.hearts
                if (hudHearts != lives) hudHearts = lives
                if (!paused.value) tick++
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(tick) {
        if (sim.consumeHurt()) KidsGameAudio.play(KidsSfx.WRONG)
        if (sim.consumeLose()) KidsGameAudio.play(KidsSfx.LOSE)
        if (sim.consumeSpring()) KidsGameAudio.play(KidsSfx.PLACE)
        if (sim.consumeWin()) KidsGameAudio.play(KidsSfx.WIN)
        if (sim.consumeStomp()) KidsGameAudio.play(KidsSfx.CORRECT)
        if (sim.consumeStars() > 0) KidsGameAudio.play(KidsSfx.CORRECT)
        if (sim.consumeMagnet()) KidsGameAudio.play(KidsSfx.PLACE)
        sim.consumeJump()
        if (travel == null && fade.value == 0f) {
            val hit = sim.consumePortal()
            if (hit != null) travel = hit
        }
    }
    androidx.compose.runtime.LaunchedEffect(travel) {
        val portal = travel ?: return@LaunchedEffect
        val resolved = withContext(Dispatchers.IO) { resolveTravel(store, portal, shown.id, rootId) }
        if (!isActive) return@LaunchedEffect
        if (resolved == null) {
            sim.dismissPortal()
            Toast.makeText(context, "Эта сцена пропала. Портал уснул", Toast.LENGTH_SHORT).show()
            travel = null
            return@LaunchedEffect
        }
        KidsGameAudio.play(KidsSfx.PLACE)
        coroutineScope {
            launch { fade.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
            launch { zoom.animateTo(1.18f, tween(340, easing = FastOutSlowInEasing)) }
        }
        rootId = resolved.familyRoot
        arrival = resolved
        zoom.snapTo(0.86f)
        coroutineScope {
            launch { fade.animateTo(0f, tween(380, easing = FastOutSlowInEasing)) }
            launch { zoom.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        }
        travel = null
    }
    if (!testMode) {
        KidsGameWinReward(KidsGames.RED_BALL, sim.won, points = 20, round = if (sim.won) shown.id.hashCode() else 0)
    }
    LaunchedEffect(sim.won, campaign?.index) {
        val level = campaign ?: return@LaunchedEffect
        if (!sim.won) return@LaunchedEffect
        val started = SystemClock.uptimeMillis()
        val collected = sim.starsCollected
        val total = shown.stars.size
        val run = campaignRun
        if (run != null) run.reachFlag(collected, total, started)
        else progress?.record(level.index, medalStars(collected, total))
        delay(RedBallCampaignRun.CLEAR_HOLD_MS)
        if (!clearHanded.value && run != null && run.advance(started + RedBallCampaignRun.CLEAR_HOLD_MS, false)) {
            clearHanded.value = true
            onCampaignMoved()
        }
    }
    val storyLine = sim.director.story
    val title = when {
        testMode -> "Проверка · ${shown.name}"
        shown.builtin -> "Красный мяч"
        else -> shown.name
    }
    val progress = if (sim.stars.isNotEmpty()) {
        sim.starsCollected / sim.stars.size.toFloat()
    } else {
        val span = (shown.door.l + shown.door.r) * 0.5f - shown.startX
        if (kotlin.math.abs(span) < 1f) 0f else ((sim.ballX - shown.startX) / span).coerceIn(0f, 1f)
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF7EC8F5))) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                    alpha = 1f - 0.2f * fade.value
                },
        ) {
            @Suppress("UNUSED_VARIABLE")
            val frame = tick
            drawRedBallPlay(sim, skin)
        }
        if (fade.value > 0.01f) {
            Canvas(Modifier.fillMaxSize()) {
                val cover = fade.value
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFE9D5FF).copy(alpha = 0.08f * cover),
                            Color(0xFF6D28D9).copy(alpha = 0.55f * cover),
                            Color(0xFF1E1B4B).copy(alpha = 0.94f * cover),
                        ),
                        center = center,
                        radius = size.minDimension * (0.18f + 0.9f * cover),
                    ),
                    radius = size.maxDimension,
                    center = center,
                )
            }
        }
        HeartHud(
            hearts = hudHearts,
            icon = skin?.bitmap(RedBallSkinSlot.ICON_HEART),
            resetKey = sim,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 12.dp, top = 8.dp)
                .align(Alignment.TopStart),
        )
        val frame = tick
        if (frame >= 0 && (sim.submerged || sim.breath < 0.995f)) {
            BreathMeter(
                breath = sim.breath,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 14.dp, top = 52.dp)
                    .align(Alignment.TopStart),
            )
        }
        if (!sim.won && !sim.dead && travel == null) {
            PauseButton(
                Modifier
                    .statusBarsPadding()
                    .padding(top = 6.dp)
                    .align(Alignment.TopCenter),
                icon = skin?.bitmap(RedBallSkinSlot.ICON_PAUSE),
                onClick = { paused.value = true },
            )
        }
        StarBar(
            progress = progress,
            magnetOn = sim.magnetTime > 0f,
            starIcon = skin?.bitmap(RedBallSkinSlot.ICON_STAR),
            coinIcon = skin?.bitmap(RedBallSkinSlot.ICON_COIN),
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 10.dp, end = 12.dp)
                .align(Alignment.TopEnd),
        )
        val compactHud = redBallPhoneLandscape()
        val movePad = if (compactHud) 64.dp else 92.dp
        val divePad = if (compactHud) 56.dp else 74.dp
        val jumpPad = if (compactHud) 72.dp else 104.dp
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = if (compactHud) 8.dp else 16.dp, bottom = if (compactHud) 8.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compactHud) 6.dp else 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ArrowPad(left = true, pad = movePad, onHold = { held[0] = if (it) 1 else 0 })
            if (waterWorld) {
                UpPad(pad = divePad) { down ->
                    upHold[1] = if (down) 1 else 0
                    sim.jumpHeld = upHold[0] + upHold[1] > 0
                    if (down) sim.jump()
                }
            }
            DownPad(pad = divePad, onHold = { held[2] = if (it) 1 else 0 })
            ArrowPad(left = false, pad = movePad, onHold = { held[1] = if (it) 1 else 0 })
        }
        JumpPad(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = if (compactHud) 8.dp else 18.dp, bottom = if (compactHud) 6.dp else 14.dp)
                .size(jumpPad),
            onHold = { down ->
                upHold[0] = if (down) 1 else 0
                sim.jumpHeld = upHold[0] + upHold[1] > 0
                if (down) sim.jump()
            },
        )
        val line = storyLine
        if (!introOn && line != null && !sim.won && !sim.dead) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.94f))
                    .kidsPressable(onClick = { sim.director.dismissStory() })
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    line,
                    color = Color(0xFF7C2D12),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (introOn && campaign != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xAA16324A))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            waitForUpOrCancellation()?.consume()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White)
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Уровень ${campaign.index}. ${campaign.title}",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = Color(0xFF7C2D12),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        campaign.intro,
                        color = Color(0xFF44403C),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF7C3AED))
                            .kidsPressable(onClick = {
                                introOn = false
                                campaignRun?.dismissIntro()
                            })
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                    ) {
                        Text("В путь", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                }
            }
        }
        if (sim.won && campaign != null) {
            val finale = campaign.index >= RedBallCampaign.COUNT
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.96f))
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (finale) "Сказка пройдена!" else "Дверь открыта!",
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                    color = Color(0xFF7F1D1D),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    campaignClearLine(campaign, sim.starsCollected, shown.stars.size),
                    color = Color(0xFF44403C),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF7C3AED))
                        .kidsPressable(onClick = {
                            val run = campaignRun
                            if (run != null && !clearHanded.value && run.advance(SystemClock.uptimeMillis(), true)) {
                                clearHanded.value = true
                                onCampaignMoved()
                            }
                        })
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(
                        if (finale) "К сказке" else "Дальше",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                    )
                }
            }
        } else if (sim.won || sim.dead) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.95f))
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (sim.won) "Дверь открыта!" else "Ещё разок",
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                    color = Color(0xFF7F1D1D),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        sim.won && shown.builtin -> "Мяч докатился сам, как надо"
                        sim.won -> "Получилось! Мяч добрался до двери"
                        shown.builtin -> "Ящик закрывает яму, пружина подбрасывает наверх. Влево — тележка и глубокая вода: вниз, чтобы нырнуть"
                        else -> "Шипы и злые квадраты сбоку опасны. Сверху квадрат можно раздавить"
                    },
                    color = Color(0xFF44403C),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFDC2626))
                            .kidsPressable(onClick = {
                                sim.reset()
                                hudHearts = sim.hearts
                            })
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                    ) {
                        Text("Ещё раз", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                    if (testMode) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF15803D))
                                .kidsPressable(onClick = onExit)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text("К редактору", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
        if (paused.value) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xAA16324A))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            waitForUpOrCancellation()?.consume()
                        }
                    },
            ) {
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .heightIn(max = (LocalConfiguration.current.screenHeightDp - 16).dp)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White)
                        .padding(horizontal = 20.dp, vertical = if (compactHud) 10.dp else 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF7C2D12))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Пауза",
                        fontWeight = FontWeight.Black,
                        fontSize = if (compactHud) 22.sp else 28.sp,
                        color = Color(0xFFE11D2E),
                    )
                    Spacer(Modifier.height(8.dp))
                    RedBallSkinPicker(skinId, onSkin)
                    Spacer(Modifier.height(if (compactHud) 8.dp else 16.dp))
                    PauseChoice("Дальше", Color(0xFF15803D)) { paused.value = false }
                    Spacer(Modifier.height(8.dp))
                    PauseChoice("Заново", Color(0xFFDC2626)) {
                        sim.reset()
                        hudHearts = sim.hearts
                        paused.value = false
                    }
                    Spacer(Modifier.height(8.dp))
                    PauseChoice(if (testMode) "К редактору" else "Выход", Color(0xFFB45309), onExit)
                }
            }
        }
    }
}

@Composable
private fun PauseButton(
    modifier: Modifier,
    icon: ImageBitmap?,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(54.dp)
            .clip(CircleShape)
            .then(
                if (icon == null) {
                    Modifier.border(3.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = "Пауза" }
            .kidsPressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    icon,
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Medium,
                )
            }
            return@Box
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                Modifier
                    .size(width = 5.dp, height = 18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White),
            )
            Box(
                Modifier
                    .size(width = 5.dp, height = 18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White),
            )
        }
    }
}

private data class FadingHudHeart(val index: Int, val token: Int)

@Composable
private fun HeartHud(
    hearts: Int,
    icon: ImageBitmap?,
    resetKey: Any,
    modifier: Modifier = Modifier,
) {
    val shown = visibleHudHeartCount(hearts)
    val previous = remember(resetKey) { intArrayOf(shown) }
    val fading = remember(resetKey) { mutableStateListOf<FadingHudHeart>() }
    val nextToken = remember(resetKey) { intArrayOf(0) }
    if (shown != previous[0]) {
        val change = hudHeartsAfterLoss(previous[0], shown)
        previous[0] = change.shown
        if (change.fading.isEmpty()) {
            fading.clear()
        } else {
            for (index in change.fading) {
                nextToken[0] += 1
                fading.add(FadingHudHeart(index, nextToken[0]))
            }
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(shown) {
            HudHeartCanvas(icon)
        }
        fading.sortedBy { it.index }.forEach { fade ->
            key(fade.index, fade.token) {
                PopHudHeart(icon) { fading.remove(fade) }
            }
        }
    }
}

@Composable
private fun HudHeartCanvas(icon: ImageBitmap?) {
    Canvas(Modifier.size(width = 36.dp, height = 32.dp)) {
        drawHudHeart(filled = true, icon = icon)
    }
}

@Composable
private fun PopHudHeart(icon: ImageBitmap?, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val finish = rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(HUD_HEART_FADE_MS, easing = LinearEasing))
        finish.value()
    }
    Canvas(
        Modifier
            .size(width = 36.dp, height = 32.dp)
            .graphicsLayer {
                val pop = hudHeartPop(progress.value)
                scaleX = pop.scale
                scaleY = pop.scale
                alpha = pop.alpha
            },
    ) {
        drawHudHeart(filled = true, icon = icon)
    }
}

@Composable
private fun StarBar(
    progress: Float,
    magnetOn: Boolean,
    starIcon: ImageBitmap?,
    coinIcon: ImageBitmap?,
    modifier: Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(40.dp)) { drawHudStarMedal(magnetOn, starIcon) }
        Box(
            Modifier
                .padding(start = 4.dp)
                .width(112.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFE4E8EC).copy(alpha = 0.92f))
                .border(
                    2.dp,
                    if (magnetOn) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.95f),
                    RoundedCornerShape(999.dp),
                ),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFFFE38A), Color(0xFFF5B431))),
                    ),
            )
        }
        if (coinIcon != null) {
            Canvas(
                Modifier
                    .padding(start = 6.dp)
                    .size(30.dp)
                    .semantics { contentDescription = "Монета" },
            ) {
                drawImage(
                    coinIcon,
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
    }
}

private val menuBrown = Color(0xFF7C2D12)
private val menuBrownSoft = Color(0xFF9A3412)

/**
 * Подписи меню поверх неба. Цвет задаёт глава:
 * у «Тёмного леса» и «Водного мира» небо тёмное и текст светлый,
 * у «Солнечной пустыни» закат яркий и текст тёмный.
 * У пустыни обводка светлая, у водного мира тёмная: верх синего градиента ещё бирюзовый.
 */
private fun RedBallSkinId.menuTitleColor(): Color =
    if (menuInk == 0L) menuBrown else Color(menuInk)

private fun RedBallSkinId.menuSubtitleColor(): Color =
    if (menuInkSoft == 0L) menuBrownSoft else Color(menuInkSoft)

/** Обводка подписи, если верх неба спорит с цветом текста. */
private fun RedBallSkinId.skyHalo(): Shadow? {
    if (menuHalo == 0L) return null
    return Shadow(
        color = Color(menuHalo),
        offset = Offset(0f, 0.8f),
        blurRadius = 6f,
    )
}

private fun TextStyle.withSkyHalo(halo: Shadow?): TextStyle =
    if (halo == null) this else copy(shadow = halo)

@Composable
internal fun RedBallSkinPicker(
    selected: RedBallSkinId,
    onSelect: (RedBallSkinId) -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = Color(0xFF7C2D12),
    labelHalo: Shadow? = null,
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Вид",
            color = labelColor,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            style = LocalTextStyle.current.withSkyHalo(labelHalo),
        )
        for (id in RedBallSkins.selectable) {
            val on = id == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (on) Color(0xFF15803D) else Color.White.copy(alpha = 0.92f))
                    .semantics { contentDescription = id.title }
                    .defaultMinSize(minHeight = 44.dp)
                    .kidsPressable(onClick = { onSelect(id) })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    id.title,
                    color = if (on) Color.White else Color(0xFF7C2D12),
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun PauseChoice(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .kidsPressable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
    }
}

@Composable
private fun JumpPad(modifier: Modifier, onHold: (Boolean) -> Unit) {
    val hold = rememberUpdatedState(onHold)
    Box(
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Прыжок" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    hold.value(true)
                    waitForUpOrCancellation()?.consume()
                    hold.value(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val r = size.minDimension / 2f - stroke
            val center = this.center
            drawCircle(Color.White.copy(alpha = 0.14f), r, center)
            drawCircle(Color.White.copy(alpha = 0.92f), r, center, style = Stroke(stroke))
            val s = r * 0.42f
            val path = Path().apply {
                moveTo(center.x - s, center.y + s * 0.2f)
                lineTo(center.x, center.y - s * 0.65f)
                lineTo(center.x + s, center.y + s * 0.2f)
            }
            drawPath(
                path,
                Color.White.copy(alpha = 0.95f),
                style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun ArrowPad(left: Boolean, pad: androidx.compose.ui.unit.Dp, onHold: (Boolean) -> Unit) {
    val hold = rememberUpdatedState(onHold)
    Box(
        Modifier
            .size(pad)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = if (left) "Влево" else "Вправо" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    hold.value(true)
                    waitForUpOrCancellation()?.consume()
                    hold.value(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = size.minDimension * 0.16f
            val path = Path().apply {
                if (left) {
                    moveTo(size.width - inset, inset)
                    lineTo(inset, size.height / 2f)
                    lineTo(size.width - inset, size.height - inset)
                } else {
                    moveTo(inset, inset)
                    lineTo(size.width - inset, size.height / 2f)
                    lineTo(inset, size.height - inset)
                }
                close()
            }
            drawPath(path, Color.White.copy(alpha = 0.14f))
            drawPath(
                path,
                Color.White.copy(alpha = 0.92f),
                style = Stroke(width = stroke, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun UpPad(pad: androidx.compose.ui.unit.Dp, onHold: (Boolean) -> Unit) {
    val hold = rememberUpdatedState(onHold)
    Box(
        Modifier
            .size(pad)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Вверх" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    hold.value(true)
                    waitForUpOrCancellation()?.consume()
                    hold.value(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = size.minDimension * 0.2f
            val path = Path().apply {
                moveTo(inset, size.height - inset)
                lineTo(size.width / 2f, inset)
                lineTo(size.width - inset, size.height - inset)
                close()
            }
            drawPath(path, Color.White.copy(alpha = 0.14f))
            drawPath(
                path,
                Color(0xFFD7F4FF).copy(alpha = 0.95f),
                style = Stroke(width = stroke, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun DownPad(pad: androidx.compose.ui.unit.Dp, onHold: (Boolean) -> Unit) {
    val hold = rememberUpdatedState(onHold)
    Box(
        Modifier
            .size(pad)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Вниз" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    hold.value(true)
                    waitForUpOrCancellation()?.consume()
                    hold.value(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = size.minDimension * 0.2f
            val path = Path().apply {
                moveTo(inset, inset)
                lineTo(size.width - inset, inset)
                lineTo(size.width / 2f, size.height - inset)
                close()
            }
            drawPath(path, Color.White.copy(alpha = 0.14f))
            drawPath(
                path,
                Color(0xFFD7F4FF).copy(alpha = 0.95f),
                style = Stroke(width = stroke, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun BreathMeter(breath: Float, modifier: Modifier = Modifier) {
    val k = breath.coerceIn(0f, 1f)
    Column(modifier) {
        Text("Воздух", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(width = 112.dp, height = 14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.38f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(k.coerceAtLeast(0.04f))
                    .background(if (k < 0.28f) Color(0xFFDC2626) else Color(0xFF38BDF8)),
            )
        }
    }
}
