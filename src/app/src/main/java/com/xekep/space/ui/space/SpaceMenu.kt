package com.xekep.space.ui.space

import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.SandboxPresetKind
import com.xekep.space.storage.GameOptions
import com.xekep.space.storage.SandboxSlotSummary
import com.xekep.space.ui.LanguageMenuButton
import kotlin.math.*

private data class MenuConfirmation(val title: String, val message: String, val action: () -> Unit)
private enum class MenuPanel { Settings, Worlds }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpaceMenu(
    game: SpaceGameState,
    saveSummaries: List<SandboxSlotSummary?>,
    notice: String?,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    options: GameOptions? = null,
    onExport: () -> Unit = {},
    onImport: () -> Unit = {},
    orbitPhase: State<Float>? = null,
) {
    val context = LocalContext.current
    var selectedMode by rememberSaveable(game.mode) { mutableStateOf(game.mode) }
    val initialDifficulty = if (options?.learningOffered == false && game.records.values.none { it > 0 })
        ArcadeDifficulty.Easy else ArcadeDifficulty.Normal
    var difficulty by rememberSaveable(game.arcade?.difficulty) {
        mutableStateOf(game.arcade?.difficulty ?: initialDifficulty)
    }

    var preset by rememberSaveable(game.sandbox?.preset) { mutableStateOf(game.sandbox?.preset ?: SandboxPresetKind.Empty) }
    var panel by rememberSaveable { mutableStateOf<MenuPanel?>(null) }
    var info by remember { mutableStateOf(false) }
    var welcome by remember { mutableStateOf(false) }
    var goals by remember { mutableStateOf(false) }
    var roles by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    var experiments by remember { mutableStateOf(false) }
    val uriHandler=androidx.compose.ui.platform.LocalUriHandler.current
    var confirmation by remember { mutableStateOf<MenuConfirmation?>(null) }
    var naming by remember { mutableStateOf(false) }
    var sceneName by remember { mutableStateOf(game.sandbox?.name.orEmpty()) }
    val run = game.arcade?.takeIf {
        selectedMode == AppMode.Arcade && it.lives > 0
    }
    val world = game.sandbox?.takeIf { selectedMode == AppMode.Sandbox }
    val hasSelectedSession = run != null || world != null
    val newChoice = context.getString(if (selectedMode == AppMode.Sandbox) preset.labelId() else difficulty.labelId())
    val changedChoice = run?.let { it.difficulty != difficulty }
        ?: (world != null && world.preset != preset)
    val resumeDetail = when {
        world != null -> world.name + " · " + context.getString(R.string.body_count, world.bodies.size)
        run == null -> ""
        run.practice -> context.getString(R.string.practice_basic)
        run.campaignCleared && !run.endless -> context.getString(R.string.arcade_complete)
        else -> context.getString(run.difficulty.labelId()) + " · " + context.getString(R.string.wave) + " " +
            run.wave + (if (run.endless) "" else "/20") + " · " + context.getString(R.string.score) + " " + run.score.roundToInt()
    }
    val accent = when (selectedMode) {
        AppMode.Arcade -> ArcadeAmber
        AppMode.Sandbox -> SandboxBlue
    }
    val startNew: () -> Unit = {
        if (selectedMode == AppMode.Arcade) game.startArcade(difficulty)
        else {
            val empty = preset == SandboxPresetKind.Empty
            game.startSandbox(preset,context.getString(preset.labelId()),
                collisionsEnabled = empty || game.sandbox?.collisionsEnabled == true,
                collisionMode = if (empty) com.xekep.space.sim.SandboxCollisionMode.Debris
                    else game.sandbox?.collisionMode ?: com.xekep.space.sim.SandboxCollisionMode.Merge)
            if (empty) {
                game.beginPlacement()
                game.setPlacement(game.draft?.copy(evolving=false))
            }
        }
    }
    val newSession: () -> Unit = {
        confirmation=if (selectedMode == AppMode.Arcade)
            MenuConfirmation(context.getString(R.string.new_run_question),context.getString(R.string.new_run_confirmation),startNew)
        else MenuConfirmation(context.getString(R.string.new_universe_question),context.getString(R.string.new_universe_confirmation),startNew)
    }
    val practice: () -> Unit = {
        panel=null
        val action={
            game.beginTutorial(selectedMode,context.getString(R.string.empty_space))
        }
        if (hasSelectedSession) confirmation=MenuConfirmation(context.getString(R.string.practice_question),
            context.getString(R.string.practice_confirmation),action)
        else action()
    }

    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            LanguageMenuButton(Modifier.widthIn(max=180.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick={ panel=MenuPanel.Settings },modifier=Modifier.testTag("open-settings")
                .semantics { contentDescription=context.getString(R.string.settings) }) {
                SettingsGlyph(Modifier.size(22.dp),Color.White)
            }
        }
    }
    val launchShape = panelCut(14.dp)
    val primary: @Composable () -> Unit = {
        Button(onClick={
            if (hasSelectedSession) game.enterMode(selectedMode)
            else if (selectedMode == AppMode.Arcade && options != null && !options.learningOffered && game.records.values.none { it > 0 } && saveSummaries.none { it != null }) welcome=true
            else startNew()
        },enabled=!game.recoveryLoading,
            modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("menu-primary").retroFrame(accent),shape=launchShape,
            colors=ButtonDefaults.buttonColors(containerColor=if (changedChoice) accent.copy(alpha=.12f) else accent,
                contentColor=if (changedChoice) accent else Color(0xFF041018))) {
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Text(context.getString(if (hasSelectedSession) R.string.resume_game else if (selectedMode != AppMode.Sandbox)
                    R.string.start_game else R.string.create_universe),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
                if (hasSelectedSession) Text(resumeDetail, Modifier.testTag("resume-detail"),
                    style=MaterialTheme.typography.labelSmall, maxLines=1, overflow=TextOverflow.Ellipsis)
            }
        }
    }
    val links: @Composable () -> Unit = {
        val large = LocalDensity.current.fontScale > 1.2f
        val linkStyle = if (large) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge
        val linkColors = ButtonDefaults.textButtonColors(contentColor=accent)
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            if (selectedMode == AppMode.Sandbox) {
                TextButton(onClick={ panel=MenuPanel.Worlds },enabled=!game.recoveryLoading,
                    colors=linkColors, shape=panelCut(),contentPadding=PaddingValues(horizontal=2.dp),
                    modifier=Modifier.weight(.6f).testTag("open-worlds")) {
                    Text(context.getString(R.string.worlds),style=linkStyle)
                }
                TextButton(onClick={ experiments=true },enabled=!game.recoveryLoading,
                    colors=linkColors,shape=panelCut(),contentPadding=PaddingValues(horizontal=2.dp),
                    modifier=Modifier.weight(1.2f).testTag("open-experiments")) {
                    Text(context.getString(R.string.experiments),style=linkStyle,textAlign=TextAlign.Center)
                }
            } else {
                Text(context.getString(R.string.menu_record,game.recordFor(difficulty).roundToInt()),
                    Modifier.weight(1f),style=linkStyle,color=Color(0xFFBFCDD7))
                Text(context.getString(R.string.score) + " ×" + String.format(LocalConfiguration.current.locales[0],"%.1f",difficulty.scoreFactor),
                    style=linkStyle,color=accent)
            }
            InfoButton { info=true }
        }
    }
    val choices: @Composable (Boolean, Dp) -> Unit = { linksAtLeft, gap ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            AppMode.entries.forEach { mode ->
                ModeTab(mode,selectedMode == mode,accent,Modifier.weight(1f).fillMaxHeight()) { selectedMode=mode }
            }
        }
        if (hasSelectedSession) primary()
        if (selectedMode == AppMode.Arcade) DifficultyChoices(difficulty,gap) { difficulty=it }
        else WorldChoices(preset) { preset=it }
        if (!linksAtLeft) links()
        if (selectedMode == AppMode.Arcade) {
            TextButton(onClick={ goals=true },modifier=Modifier.fillMaxWidth().testTag("open-goals"),shape=panelCut(),
                colors=ButtonDefaults.textButtonColors(contentColor=ArcadeAmber,containerColor=HudInk),
                contentPadding=PaddingValues(horizontal=12.dp)) {
                val large = LocalDensity.current.fontScale > 1.2f
                Text(context.getString(R.string.arcade_goals),Modifier.weight(1f),
                    style=if (large) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium)
                if (!large) ArcadeGoal.entries.forEach { goal ->
                    val color=if (goal in game.completedGoals) ArcadeAmber else Color(0xFF536275)
                    PixelCanvas(Modifier.padding(end=5.dp).size(9.dp)) {
                        drawPath(Path().apply {
                            moveTo(center.x,0f)
                            lineTo(size.width,center.y)
                            lineTo(center.x,size.height)
                            lineTo(0f,center.y)
                            close()
                        },color)
                    }
                }
                Text("${game.completedGoals.size}/${ArcadeGoal.entries.size}  ›",Modifier.padding(start=6.dp),style=MaterialTheme.typography.labelMedium)
            }
        }
        if (notice != null) Text(notice,Modifier.fillMaxWidth(),textAlign=TextAlign.Center,
            style=MaterialTheme.typography.bodySmall,color=accent)
        if (!hasSelectedSession) primary()
        if (hasSelectedSession) TextButton(onClick=newSession,enabled=!game.recoveryLoading,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("new-session"), shape=launchShape,
            colors=ButtonDefaults.textButtonColors(containerColor=if (changedChoice) accent else HudInk,
                contentColor=if (changedChoice) Color(0xFF041018) else accent)) {
            val action = when (selectedMode) {
                AppMode.Arcade -> R.string.new_game
                AppMode.Sandbox -> R.string.new_world
            }
            Text(context.getString(action) + " · " + newChoice, textAlign=TextAlign.Center)
        }
    }
    if (panel == MenuPanel.Settings) {
        SettingsScreen(options, game.recoveryLoading, onClose={ panel=null }, onPractice=practice,
            onFlight={
                panel=null
                val action={ game.beginFlightPractice(options?.flightControl == com.xekep.space.input.FlightControlMode.Joystick,
                    context.getString(R.string.practice_flight)) }
                if (game.sandbox != null) confirmation=MenuConfirmation(context.getString(R.string.practice_question),
                    context.getString(R.string.practice_confirmation),action) else action()
            },
            onRoles={ roles=true }, onPrivacy={ privacy=true },
            onSupport={ uriHandler.openUri("https://github.com/Xekep/Space/issues") })
    } else BoxWithConstraints(Modifier.fillMaxSize().background(if (orbitPhase == null) Color(0xFF060910) else Color.Transparent)
        .safeDrawingPadding().padding(horizontal=22.dp,vertical=8.dp), contentAlignment=Alignment.Center) {
        val wide = maxWidth > maxHeight * 1.3f && maxWidth >= 520.dp
        val height = maxHeight
        val spacing = if (height < 680.dp) 2.dp else 8.dp
        if (wide) {
            val linksAtLeft = hasSelectedSession || height < 328.dp
            Row(Modifier.widthIn(max=920.dp).fillMaxWidth().verticalScroll(rememberScrollState()).testTag("menu-content"),
                horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f).heightIn(min=height),verticalArrangement=Arrangement.SpaceBetween) {
                    header()
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        SpaceWordmark()
                        if (linksAtLeft) links()
                    }
                }
                Column(Modifier.weight(1.2f),verticalArrangement=Arrangement.spacedBy(2.dp)) { choices(linksAtLeft,2.dp) }
            }
        } else {
            Column(Modifier.widthIn(max=440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min=height).testTag("menu-content"),verticalArrangement=Arrangement.SpaceBetween) {
                header()
                Column(Modifier.fillMaxWidth().padding(bottom=minOf(36.dp,height*.04f)),
                    verticalArrangement=Arrangement.spacedBy(spacing)) {
                    if (!hasSelectedSession || height >= 680.dp) Box(Modifier.fillMaxWidth().padding(top=8.dp,bottom=if (hasSelectedSession || height < 680.dp) 4.dp else minOf(28.dp,height*.03f)),
                        contentAlignment=Alignment.Center) {
                        if (hasSelectedSession) Box(Modifier.widthIn(max=190.dp)) { SpaceWordmark() }
                        else SpaceWordmark()
                    }
                    choices(false,spacing)
                }
            }
        }
    }

    if (panel == MenuPanel.Worlds) {
        ModalBottomSheet(onDismissRequest={ panel=null },sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
            containerColor=Color(0xFF0B1425),contentColor=MaterialTheme.colorScheme.onSurface,shape=panelCut(16.dp)) {
            Column(Modifier.widthIn(max=520.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(horizontal=20.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(context.getString(R.string.worlds),
                        Modifier.weight(1f),color=SandboxBlue,style=MaterialTheme.typography.titleLarge)
                    TextButton(onClick={ panel=null },modifier=Modifier.testTag("close-menu-panel")) { Text(context.getString(R.string.close)) }
                }
                Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp)
                    .testTag("worlds-panel"),
                    verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    game.sandbox?.let { scene ->
                        Text(scene.name + if (game.dirty) context.getString(R.string.unsaved_changes) else "",
                            style=MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick={ sceneName=scene.name; naming=true },modifier=Modifier.testTag("rename-world")) { Text(context.getString(R.string.rename)) }
                            TextButton(onClick={ panel=null; onExport() },modifier=Modifier.testTag("export-world")) { Text(context.getString(R.string.export_scene)) }
                        }
                    }
                    TextButton(onClick={
                        if (game.sandbox == null) { panel=null; onImport() }
                        else confirmation=MenuConfirmation(context.getString(R.string.import_question),context.getString(R.string.import_confirmation)) { panel=null; onImport() }
                    },modifier=Modifier.testTag("import-world")) { Text(context.getString(R.string.import_scene)) }
                    if (notice != null) Text(notice,style=MaterialTheme.typography.bodySmall,color=accent)
                    (1..3).forEach { slot ->
                        SandboxSlotRow(slot,saveSummaries.getOrNull(slot-1),
                            onSave={
                                if (saveSummaries.getOrNull(slot-1) == null) onSaveSlot(slot)
                                else confirmation=MenuConfirmation(context.getString(R.string.replace_slot_question,slot),context.getString(R.string.replace_slot_confirmation)) { onSaveSlot(slot) }
                            },onLoad={
                                if (game.sandbox == null) onLoadSlot(slot)
                                else confirmation=MenuConfirmation(context.getString(R.string.load_slot_question,slot),context.getString(R.string.load_slot_confirmation)) { onLoadSlot(slot) }
                            },canSave=game.sandbox != null)
                    }
                }
            }
        }
    }
    if (welcome) AlertDialog(shape=panelCut(16.dp),titleContentColor=accent,containerColor=Color(0xFF0B1425),onDismissRequest={ welcome=false },modifier=Modifier.testTag("welcome-practice"),
        title={ Text(context.getString(R.string.welcome_practice)) },text={ Text(context.getString(if (selectedMode == AppMode.Sandbox) R.string.welcome_sandbox_help else R.string.welcome_practice_help)) },
        confirmButton={ TextButton(onClick={ options?.let { it.learningOffered=true; it.save() }; welcome=false; game.beginTutorial(selectedMode,context.getString(R.string.empty_space)) },modifier=Modifier.testTag("welcome-learn")) { Text(context.getString(R.string.practice_basic)) } },
        dismissButton={ TextButton(onClick={ options?.let { it.learningOffered=true; it.save() }; welcome=false; startNew() },modifier=Modifier.testTag("welcome-skip")) { Text(context.getString(R.string.skip)) } })
    if (goals) ArcadeGoalsDialog(game,options) { goals=false }
    if (roles) FleetRolesDialog { roles=false }
    if (privacy) PrivacyDialog { privacy=false }
    if (experiments) ExperimentDialog(onDismiss={ experiments=false },onStart={ kind ->
        val action={ panel=null; experiments=false; game.beginExperiment(kind,context.getString(kind.title)) }
        if (game.sandbox != null) confirmation=MenuConfirmation(context.getString(R.string.new_universe_question),context.getString(R.string.new_universe_confirmation),action) else action()
    })
    if (info) AlertDialog(shape=panelCut(16.dp),titleContentColor=accent,containerColor=Color(0xFF0B1425),onDismissRequest={ info=false },
        title={ Text(context.getString(if (selectedMode != AppMode.Sandbox) difficulty.labelId() else preset.labelId())) },
        text={ Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            if (selectedMode == AppMode.Arcade) {
                Text(context.getString(R.string.difficulty_details,difficulty.lives,difficulty.scoreFactor.toString()))
                Text(context.getString(R.string.clean_wave_rule))
            } else Text(context.getString(preset.descriptionId()))
        } },confirmButton={ TextButton(onClick={ info=false }) { Text(context.getString(R.string.close)) } })
    confirmation?.let { pending ->
        AlertDialog(shape=panelCut(16.dp),titleContentColor=accent,containerColor=Color(0xFF0B1425),onDismissRequest={ confirmation=null },title={ Text(pending.title) },text={ Text(pending.message) },
            confirmButton={ TextButton(onClick={ confirmation=null; pending.action() },modifier=Modifier.testTag("confirm-action")) { Text(context.getString(R.string.confirm)) } },
            dismissButton={ TextButton(onClick={ confirmation=null }) { Text(context.getString(R.string.keep_current)) } })
    }
    if (naming) AlertDialog(shape=panelCut(16.dp),titleContentColor=accent,containerColor=Color(0xFF0B1425),onDismissRequest={ naming=false },title={ Text(context.getString(R.string.name_universe)) },
        text={ OutlinedTextField(sceneName,{ sceneName=it.take(40) },singleLine=true,label={ Text(context.getString(R.string.name)) },modifier=Modifier.testTag("world-name")) },
        confirmButton={ TextButton(onClick={ game.renameSandbox(sceneName); naming=false },enabled=sceneName.isNotBlank(),modifier=Modifier.testTag("save-world-name")) { Text(context.getString(R.string.save)) } },
        dismissButton={ TextButton(onClick={ naming=false }) { Text(context.getString(R.string.cancel)) } })
}

@Composable
private fun ModeTab(mode: AppMode,active: Boolean,accent: Color,modifier: Modifier,onClick: () -> Unit) {
    val context=LocalContext.current
    Surface(onClick=onClick,modifier=modifier.testTag("mode-${mode.name}").semantics { selected=active; role=Role.Tab },color=Color.Transparent) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom) {
            Box(Modifier.fillMaxWidth().heightIn(min=48.dp).padding(horizontal=4.dp),contentAlignment=Alignment.Center) {
                Text(context.getString(mode.labelId()),style=if (LocalDensity.current.fontScale > 1.2f) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                    fontWeight=if (active) FontWeight.Bold else FontWeight.Normal,color=if (active) accent else Color(0xFFE3EBF5))
            }
            HorizontalDivider(thickness=2.dp,color=if (active) accent else Color.White.copy(alpha=.06f))
        }
    }
}

@Composable
private fun InfoButton(onClick: () -> Unit) {
    val context=LocalContext.current
    IconButton(onClick,Modifier.testTag("menu-info").semantics { contentDescription=context.getString(R.string.details) }) {
        Text("ⓘ",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SpaceWordmark() {
    PixelCanvas(Modifier.fillMaxWidth().aspectRatio(6.5f).semantics { contentDescription="Space" }) {
        // Five cut strokes on a 130 x 20 grid.
        scale(size.width/130f,size.height/20f,Offset.Zero) {
            fun stroke(vararg xy: Float) {
                val path = Path().apply {
                    moveTo(xy[0],xy[1])
                    for (i in 2 until xy.size step 2) lineTo(xy[i],xy[i+1])
                }
                drawPath(path, Color(0xFFF3F5F0), style=Stroke(3.6f,join=StrokeJoin.Bevel))
            }
            stroke(22f,2f, 5f,2f, 2f,5f, 2f,8f, 4f,10f, 19f,10f, 21f,12f, 21f,15f, 18f,18f, 1f,18f)
            stroke(30f,20f, 30f,2f, 47f,2f, 50f,5f, 50f,9f, 47f,12f, 35f,12f)
            stroke(56f,19f, 66f,2f, 68f,2f, 78f,19f)
            drawPath(Path().apply { moveTo(63f,18f); lineTo(67f,11f); lineTo(71f,18f); close() },Color(0xFFFFB064))
            stroke(104f,2f, 88f,2f, 85f,5f, 85f,15f, 88f,18f, 104f,18f)
            stroke(130f,2f, 112f,2f, 112f,18f, 130f,18f)
            stroke(117f,10f, 129f,10f)
        }
    }
}

@Composable
private fun SettingsGlyph(modifier: Modifier,color: Color) {
    PixelCanvas(modifier) {
        val r=size.minDimension*.32f
        drawCircle(color,r,style=Stroke(1.5.dp.toPx()))
        drawCircle(color,r*.38f,style=Stroke(1.5.dp.toPx()))
        repeat(8) { n ->
            val angle=n*PI/4
            val direction=Offset(cos(angle).toFloat(),sin(angle).toFloat())
            drawLine(color,center+direction*r,center+direction*(r*1.35f),2.dp.toPx())
        }
    }
}
