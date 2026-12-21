package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ExerciseDefinition
import com.example.ui.theme.ElectricGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ExerciseAnimType {
    SQUAT,
    PUSH_UP,
    BENCH_PRESS,
    PULL_UP,
    ROW,
    DEADLIFT,
    LUNGE,
    OVERHEAD_PRESS,
    LATERAL_RAISE,
    PLANK,
    HANGING_KNEE_RAISE,
    BICEP_CURL,
    TRICEP_DIP,
    GLUTE_BRIDGE,
    MOUNTAIN_CLIMBER,
    BURPEE,
    HIP_FLEXOR_STRETCH,
    CAT_COW,
    INVERTED_ROW,
    FARMERS_CARRY
}

data class ExerciseSimMeta(
    val type: ExerciseAnimType,
    val tempoLabel: String,
    val breathingCue: String,
    val loweringCue: String,
    val peakCue: String,
    val equipmentLabel: String
)

fun resolveExerciseSimMeta(name: String, muscleGroup: String = ""): ExerciseSimMeta {
    val n = name.lowercase()
    return when {
        "goblet" in n || "squat" in n && "split" !in n -> ExerciseSimMeta(
            ExerciseAnimType.SQUAT, "3-1-2-0", "Inhale down • Exhale driving up",
            "Sit hips back, chest tall, knees tracking toes", "Drive through mid-foot & squeeze glutes",
            if ("goblet" in n) "Dumbbell" else "Barbell"
        )
        "bulgarian" in n || "lunge" in n || "split squat" in n -> ExerciseSimMeta(
            ExerciseAnimType.LUNGE, "2-1-2-0", "Inhale lowering • Exhale standing",
            "Lower back knee under control, upright torso", "Push strongly through front heel",
            if ("bulgarian" in n) "Bench + Dumbbells" else "Bodyweight"
        )
        "romanian" in n || "deadlift" in n || "rdl" in n -> ExerciseSimMeta(
            ExerciseAnimType.DEADLIFT, "3-1-2-0", "Brace deep • Exhale past knees",
            "Hinge hips back, flat spine, keep bar/weights close", "Drive hips forward and lock out tall",
            if ("barbell" in n) "Barbell" else "Dumbbells"
        )
        "push-up" in n || "push up" in n -> ExerciseSimMeta(
            ExerciseAnimType.PUSH_UP, "2-1-1-0", "Inhale down • Exhale pressing",
            "Keep plank line straight, elbows at ~45°", "Press floor away to full shoulder extension",
            "Bodyweight"
        )
        "incline" in n || "bench" in n -> ExerciseSimMeta(
            ExerciseAnimType.BENCH_PRESS, "3-1-1-0", "Inhale lowering • Exhale press",
            "Retract shoulder blades, lower to chest smoothly", "Press evenly overhead without locking hard",
            if ("incline" in n) "Incline Bench" else "Flat Bench"
        )
        "pull-up" in n || "chin-up" in n -> ExerciseSimMeta(
            ExerciseAnimType.PULL_UP, "2-1-2-0", "Exhale pulling • Inhale down",
            "Lower smoothly to full hang under control", "Pull chest to bar, drive elbows to ribs",
            "Pull-Up Bar"
        )
        "inverted row" in n -> ExerciseSimMeta(
            ExerciseAnimType.INVERTED_ROW, "2-1-2-0", "Exhale pulling • Inhale down",
            "Keep hips lifted and core braced straight", "Pull sternum to bar, squeeze shoulder blades",
            "Low Bar / TRX"
        )
        "bent-over" in n || "row" in n -> ExerciseSimMeta(
            ExerciseAnimType.ROW, "2-1-2-0", "Exhale rowing • Inhale lowering",
            "Hinge flat back, extend arms toward floor", "Row elbows back and squeeze lats",
            "Dumbbells"
        )
        "overhead" in n || "shoulder press" in n || "pike" in n -> ExerciseSimMeta(
            ExerciseAnimType.OVERHEAD_PRESS, "2-1-2-0", "Inhale down • Exhale pressing",
            "Lower weights to ear level, ribs tucked", "Press straight overhead without arching back",
            "Dumbbells"
        )
        "lateral raise" in n || "band raise" in n -> ExerciseSimMeta(
            ExerciseAnimType.LATERAL_RAISE, "2-1-3-0", "Exhale lifting • Inhale down",
            "Lower smoothly resisting gravity", "Lift arms to shoulder height with soft elbows",
            "Dumbbells"
        )
        "bicep" in n || "curl" in n -> ExerciseSimMeta(
            ExerciseAnimType.BICEP_CURL, "2-1-3-0", "Exhale curling • Inhale down",
            "Lower slowly without swinging torso", "Squeeze biceps at top, elbows pinned",
            "Dumbbells"
        )
        "dip" in n -> ExerciseSimMeta(
            ExerciseAnimType.TRICEP_DIP, "2-1-2-0", "Inhale down • Exhale pressing",
            "Bend elbows back to ~90° smoothly", "Press tall locking triceps gently",
            "Bench / Bars"
        )
        "plank" in n || "dead bug" in n -> ExerciseSimMeta(
            ExerciseAnimType.PLANK, "HOLD", "Steady nasal breaths throughout",
            "Keep hips level, squeeze glutes & abs", "Drive forearms into floor & lengthen spine",
            "Floor Mat"
        )
        "hanging" in n || "knee raise" in n || "crunch" in n -> ExerciseSimMeta(
            ExerciseAnimType.HANGING_KNEE_RAISE, "2-1-2-0", "Exhale tucking • Inhale down",
            "Stop swing and lower legs slowly", "Curl pelvis up toward ribs",
            "Pull-Up Bar"
        )
        "bridge" in n || "hip thrust" in n -> ExerciseSimMeta(
            ExerciseAnimType.GLUTE_BRIDGE, "2-2-2-0", "Exhale lifting • Inhale down",
            "Tap hips lightly without losing core brace", "Drive heels down, hold glute squeeze at top",
            "Floor Mat"
        )
        "climber" in n || "high knees" in n -> ExerciseSimMeta(
            ExerciseAnimType.MOUNTAIN_CLIMBER, "FAST", "Rhythmic sharp exhales",
            "Keep shoulders stacked over wrists", "Drive knees briskly toward chest",
            "Bodyweight"
        )
        "burpee" in n -> ExerciseSimMeta(
            ExerciseAnimType.BURPEE, "STEADY", "Exhale on jump • Control plank",
            "Drop hands & step/hop into strong plank", "Explode up overhead with soft landing",
            "Bodyweight"
        )
        "hip flexor" in n || "stretch" in n -> ExerciseSimMeta(
            ExerciseAnimType.HIP_FLEXOR_STRETCH, "HOLD", "Slow deep exhales into stretch",
            "Tuck tailbone gently to feel front hip open", "Stay tall, glide forward smoothly",
            "Floor Mat"
        )
        "cat" in n || "cow" in n || "child" in n -> ExerciseSimMeta(
            ExerciseAnimType.CAT_COW, "3-1-3-1", "Inhale arch • Exhale round spine",
            "Drop belly, lift chest and gaze up", "Round spine high and press palms down",
            "Floor Mat"
        )
        "carry" in n || "suitcase" in n -> ExerciseSimMeta(
            ExerciseAnimType.FARMERS_CARRY, "WALK", "Short braced breaths while walking",
            "Pack shoulders down, ribs stacked over hips", "Walk tall with steady controlled steps",
            "Dumbbells"
        )
        else -> when (muscleGroup.lowercase()) {
            "chest" -> ExerciseSimMeta(ExerciseAnimType.PUSH_UP, "2-1-1-0", "Inhale down • Exhale up", "Lower smoothly with control", "Press back to start", "Bodyweight")
            "back" -> ExerciseSimMeta(ExerciseAnimType.ROW, "2-1-2-0", "Exhale pull • Inhale lower", "Extend with flat spine", "Squeeze back muscles", "Weights")
            "legs" -> ExerciseSimMeta(ExerciseAnimType.SQUAT, "3-1-2-0", "Inhale down • Exhale up", "Lower under control", "Drive through mid-foot", "Bodyweight")
            "shoulders" -> ExerciseSimMeta(ExerciseAnimType.OVERHEAD_PRESS, "2-1-2-0", "Inhale down • Exhale up", "Lower with ribs down", "Press tall overhead", "Weights")
            "arms" -> ExerciseSimMeta(ExerciseAnimType.BICEP_CURL, "2-1-3-0", "Exhale flex • Inhale extend", "Control negative phase", "Squeeze at peak", "Weights")
            "core" -> ExerciseSimMeta(ExerciseAnimType.PLANK, "HOLD", "Steady nasal breathing", "Brace core & glutes", "Hold aligned posture", "Mat")
            "cardio" -> ExerciseSimMeta(ExerciseAnimType.MOUNTAIN_CLIMBER, "FAST", "Steady breathing pace", "Stay light on feet", "Maintain brisk rhythm", "Bodyweight")
            "mobility" -> ExerciseSimMeta(ExerciseAnimType.CAT_COW, "3-1-3-1", "Sync breath with movement", "Move slowly through range", "Pause gently at end range", "Mat")
            else -> ExerciseSimMeta(ExerciseAnimType.SQUAT, "2-1-2-0", "Control breath with reps", "Lower smoothly", "Return strong to top", "Bodyweight")
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun lerp3(a: Vec3, b: Vec3, t: Float): Vec3 =
    Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

private fun normAngleDeg(deg: Float): Float {
    val m = deg % 360f
    return if (m < 0f) m + 360f else m
}

private fun angleViewLabel(deg: Float): String {
    val d = normAngleDeg(deg)
    return when {
        d < 30f || d >= 330f -> "FRONT"
        d in 30f..65f -> "3/4 R"
        d in 65f..115f -> "SIDE R"
        d in 115f..150f -> "BACK R"
        d in 150f..210f -> "BACK"
        d in 210f..245f -> "BACK L"
        d in 245f..295f -> "SIDE L"
        else -> "3/4 L"
    }
}

/**
 * Interactive 3D 360° rotatable exercise simulation player.
 * Drag horizontally (and gently vertically) on the canvas to orbit around the animated athlete
 * in real time while exercising, or toggle Auto-Orbit to inspect all angles automatically.
 */
@Composable
fun ExerciseSimulationPlayer(
    exerciseName: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    compact: Boolean = false,
    autoPlay: Boolean = true,
    onExpand: (() -> Unit)? = null
) {
    val meta = remember(exerciseName, muscleGroup) { resolveExerciseSimMeta(exerciseName, muscleGroup) }
    var isPlaying by remember { mutableStateOf(autoPlay) }
    var autoOrbit by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var rawTime by remember { mutableFloatStateOf(0f) }
    var repCount by remember { mutableIntStateOf(0) }
    var lastCycle by remember { mutableIntStateOf(0) }

    // Default 3/4 isometric angle so limbs, plates, and depth pop immediately
    var yawDeg by remember { mutableFloatStateOf(42f) }
    var pitchDeg by remember { mutableFloatStateOf(14f) }

    val cycleDurationSec = when (meta.type) {
        ExerciseAnimType.MOUNTAIN_CLIMBER -> 1.15f
        ExerciseAnimType.BURPEE -> 2.8f
        ExerciseAnimType.PLANK, ExerciseAnimType.HIP_FLEXOR_STRETCH -> 3.6f
        ExerciseAnimType.CAT_COW -> 3.8f
        else -> 2.6f
    }

    LaunchedEffect(isPlaying, autoOrbit, speed, cycleDurationSec) {
        if (!isPlaying && !autoOrbit) return@LaunchedEffect
        var prevNanos = withFrameNanos { it }
        while (isPlaying || autoOrbit) {
            val now = withFrameNanos { it }
            val dt = ((now - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            prevNanos = now
            if (isPlaying) {
                rawTime += dt * speed
                val currentCycle = (rawTime / cycleDurationSec).toInt()
                if (currentCycle > lastCycle) {
                    repCount += (currentCycle - lastCycle)
                    lastCycle = currentCycle
                }
            }
            if (autoOrbit) {
                yawDeg = normAngleDeg(yawDeg + dt * 42f)
            }
        }
    }

    val cycleProgress = (rawTime % cycleDurationSec) / cycleDurationSec
    val repPhase = ((1f - cos(cycleProgress * 2f * PI.toFloat())) / 2f).coerceIn(0f, 1f)
    val isLowering = cycleProgress < 0.5f
    val phaseLabel = when {
        meta.type == ExerciseAnimType.PLANK || meta.type == ExerciseAnimType.HIP_FLEXOR_STRETCH -> "ACTIVE HOLD"
        cycleProgress < 0.42f -> "LOWER / LOAD"
        cycleProgress < 0.56f -> "PEAK PAUSE"
        else -> "DRIVE / RETURN"
    }
    val cueText = if (isLowering) meta.loweringCue else meta.peakCue

    val glowPulse by rememberInfiniteTransition(label = "sim_glow").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0D1015))
            .border(1.dp, Color(0xFF262D38), RoundedCornerShape(18.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        autoOrbit = false
                        yawDeg = normAngleDeg(yawDeg + dragAmount.x * 0.65f)
                        pitchDeg = (pitchDeg - dragAmount.y * 0.25f).coerceIn(-12f, 38f)
                    }
                }
                .testTag("exercise_sim_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawExerciseScene3D(
                    type = meta.type,
                    phase = repPhase,
                    cycle = cycleProgress,
                    yawDeg = yawDeg,
                    pitchDeg = pitchDeg,
                    accent = ElectricGreen,
                    glow = glowPulse
                )
            }

            // Top-left live indicator + 360° angle badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(0xCC11151B),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) ElectricGreen.copy(alpha = glowPulse) else Color(0xFF8A94A6))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isPlaying) "${meta.tempoLabel}" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                Surface(
                    color = Color(0xCC11151B),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = ElectricGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${yawDeg.roundToInt()}° ${angleViewLabel(yawDeg)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricGreen
                        )
                    }
                }
            }

            // Top-right rep counter & expand button
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xCC11151B),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (meta.type == ExerciseAnimType.PLANK || meta.type == ExerciseAnimType.HIP_FLEXOR_STRETCH) {
                            "${rawTime.toInt()}s"
                        } else {
                            "REP $repCount"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElectricGreen,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (onExpand != null) {
                    IconButton(onClick = onExpand) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Expand exercise video simulation",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom subtle gradient overlay with dynamic form cue & drag hint
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD0D1015)))
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricGreen
                        )
                        if (!compact) {
                            Text(
                                text = cueText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDCE3EE),
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = "Drag to rotate 360°",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9AA7B8)
                    )
                }
            }
        }

        // Video Timeline Scrubber
        LinearProgressIndicator(
            progress = { cycleProgress },
            color = ElectricGreen,
            trackColor = Color(0xFF1F252F),
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        )

        // Controls Row: Play/Pause + Auto 360° Orbit + Reset + Speed Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isPlaying = !isPlaying }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause simulation" else "Play simulation",
                        tint = ElectricGreen
                    )
                }
                IconButton(
                    onClick = { autoOrbit = !autoOrbit },
                    modifier = Modifier.testTag("sim_orbit_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = if (autoOrbit) "Stop 360 auto-rotate" else "Start 360 auto-rotate",
                        tint = if (autoOrbit) ElectricGreen else Color(0xFFB4BDCB)
                    )
                }
                IconButton(
                    onClick = {
                        autoOrbit = false
                        yawDeg = 42f
                        pitchDeg = 14f
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset camera angle",
                        tint = Color(0xFFB4BDCB)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(0.5f to "0.5×", 1.0f to "1×", 1.5f to "1.5×").forEach { (valSpd, lbl) ->
                    Surface(
                        color = if (speed == valSpd) ElectricGreen else Color(0xFF1A2029),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { speed = valSpd }
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (speed == valSpd) Color(0xFF0A1405) else Color(0xFFB4BDCB),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseSimulationModal(
    exercise: ExerciseDefinition,
    onDismiss: () -> Unit,
    onStartExercise: (() -> Unit)? = null
) {
    val meta = remember(exercise.name, exercise.muscleGroup) {
        resolveExerciseSimMeta(exercise.name, exercise.muscleGroup)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF12151A),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(1.dp, Color(0xFF2D3441), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${exercise.muscleGroup} • ${exercise.difficulty} • ${exercise.equipment}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricGreen
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close simulation", tint = Color.White)
                    }
                }

                ExerciseSimulationPlayer(
                    exerciseName = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    height = 260.dp,
                    compact = false,
                    autoPlay = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge("Tempo ${meta.tempoLabel}", ElectricGreen)
                    PillBadge("${exercise.defaultSets}×${exercise.defaultReps}", MaterialTheme.colorScheme.secondary)
                    PillBadge("Rest ${exercise.restSeconds}s", MaterialTheme.colorScheme.tertiary)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Form Breakdown", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(exercise.instructions, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD0D8E4))
                    Text("Breathing: ${meta.breathingCue}", style = MaterialTheme.typography.bodySmall, color = ElectricGreen)
                    Text("Alternative: ${exercise.alternative}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA3B2))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onStartExercise != null) {
                        Button(
                            onClick = onStartExercise,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Train This Move")
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Got It")
                        }
                    }
                }
            }
        }
    }
}

private sealed interface DrawItem {
    val depth: Float
}

private data class LineItem(
    val a: Offset,
    val b: Offset,
    val color: Color,
    val width: Float,
    val dashed: Boolean = false,
    override val depth: Float
) : DrawItem

private data class CircleItem(
    val center: Offset,
    val radius: Float,
    val color: Color,
    val strokeWidth: Float = 0f,
    override val depth: Float
) : DrawItem

private data class RingItem(
    val center: Offset,
    val radius: Float,
    val color: Color,
    val glowRadius: Float,
    override val depth: Float
) : DrawItem

private fun DrawScope.drawExerciseScene3D(
    type: ExerciseAnimType,
    phase: Float,
    cycle: Float,
    yawDeg: Float,
    pitchDeg: Float,
    accent: Color,
    glow: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.78f
    val scale = minOf(w, h) * 0.34f
    val cameraDist = 4.6f

    val yawRad = yawDeg * (PI.toFloat() / 180f)
    val pitchRad = pitchDeg * (PI.toFloat() / 180f)
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    data class Projected(val screen: Offset, val z: Float, val persp: Float)

    fun project(v: Vec3): Projected {
        // Center figure vertically around y=0.85 so pitching rotates cleanly around the athlete
        val x = v.x
        val y = v.y - 0.85f
        val z = v.z

        // Rotate around Y axis (360° orbit)
        val rx = x * cosY + z * sinY
        val rz = -x * sinY + z * cosY

        // Rotate around X axis (pitch)
        val ry = y * cosP - rz * sinP
        val fz = y * sinP + rz * cosP

        val persp = cameraDist / (cameraDist + fz).coerceAtLeast(1.2f)
        val sx = cx + rx * scale * persp
        val sy = cy - (ry + 0.85f) * scale * persp
        return Projected(Offset(sx, sy), fz, persp)
    }

    // Subtle background studio glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(cx, h * 0.55f),
            radius = minOf(w, h) * 0.75f
        )
    )

    // 3D Floor Turntable Ring + Grid Lines
    val floorColor = Color(0xFF283240)
    val ringSegments = 36
    val ringR = 1.15f
    for (i in 0 until ringSegments) {
        val a0 = (i.toFloat() / ringSegments) * 2f * PI.toFloat()
        val a1 = ((i + 1).toFloat() / ringSegments) * 2f * PI.toFloat()
        val p0 = project(Vec3(cos(a0) * ringR, 0f, sin(a0) * ringR)).screen
        val p1 = project(Vec3(cos(a1) * ringR, 0f, sin(a1) * ringR)).screen
        val isTick = i % 9 == 0
        drawLine(
            color = if (isTick) accent.copy(alpha = 0.55f) else floorColor,
            start = p0,
            end = p1,
            strokeWidth = if (isTick) 3.5f else 2f,
            cap = StrokeCap.Round
        )
    }
    // Cross axes on turntable (Front indicator line in bright accent!)
    val f0 = project(Vec3(0f, 0f, 0f)).screen
    val fFront = project(Vec3(0f, 0f, ringR)).screen
    val fBack = project(Vec3(0f, 0f, -ringR)).screen
    val fLeft = project(Vec3(-ringR, 0f, 0f)).screen
    val fRight = project(Vec3(ringR, 0f, 0f)).screen
    drawLine(floorColor, fLeft, fRight, strokeWidth = 1.5f)
    drawLine(floorColor, f0, fBack, strokeWidth = 1.5f)
    drawLine(accent.copy(alpha = 0.45f), f0, fFront, strokeWidth = 2.5f, cap = StrokeCap.Round)

    val drawList = mutableListOf<DrawItem>()
    val bodyColor = Color(0xFFECF1F7)
    val dimLimb = Color(0xFF9DA9BA)
    val equipColor = Color(0xFF647388)
    val baseBodyW = scale * 0.14f
    val baseLimbW = scale * 0.105f
    val headR = 0.145f

    fun seg(a: Vec3, b: Vec3, color: Color = bodyColor, width: Float = baseLimbW, dashed: Boolean = false) {
        val pa = project(a)
        val pb = project(b)
        val avgP = (pa.persp + pb.persp) * 0.5f
        drawList.add(
            LineItem(
                a = pa.screen,
                b = pb.screen,
                color = color,
                width = (width * avgP).coerceAtLeast(1.5f),
                dashed = dashed,
                depth = (pa.z + pb.z) * 0.5f
            )
        )
    }

    fun joint(p: Vec3, active: Boolean = false) {
        val pp = project(p)
        if (active) {
            drawList.add(
                RingItem(
                    center = pp.screen,
                    radius = (baseBodyW * 0.42f * pp.persp).coerceAtLeast(2.5f),
                    color = accent,
                    glowRadius = baseBodyW * 1.15f * pp.persp * glow,
                    depth = pp.z - 0.01f
                )
            )
        } else {
            drawList.add(
                CircleItem(
                    center = pp.screen,
                    radius = (baseBodyW * 0.25f * pp.persp).coerceAtLeast(2f),
                    color = Color(0xFF171C24),
                    depth = pp.z - 0.005f
                )
            )
        }
    }

    fun head(center: Vec3) {
        val pc = project(center)
        val r = (headR * scale * pc.persp).coerceAtLeast(5f)
        drawList.add(CircleItem(pc.screen, r, bodyColor, depth = pc.z))
        drawList.add(CircleItem(pc.screen, r * 1.16f, accent.copy(alpha = 0.30f), strokeWidth = 2f, depth = pc.z + 0.002f))
    }

    fun dumbbell(p: Vec3, radius: Float = 0.075f) {
        val a = Vec3(p.x - 0.09f, p.y, p.z)
        val b = Vec3(p.x + 0.09f, p.y, p.z)
        seg(a, b, equipColor, baseLimbW * 0.55f)
        val pa = project(a)
        val pb = project(b)
        drawList.add(CircleItem(pa.screen, radius * scale * pa.persp, accent.copy(alpha = 0.92f), depth = pa.z))
        drawList.add(CircleItem(pb.screen, radius * scale * pb.persp, accent.copy(alpha = 0.92f), depth = pb.z))
    }

    fun barbell(centerY: Float, centerZ: Float, halfWidth: Float = 0.72f, plateR: Float = 0.17f) {
        val left = Vec3(-halfWidth, centerY, centerZ)
        val right = Vec3(halfWidth, centerY, centerZ)
        seg(left, right, equipColor, baseLimbW * 0.58f)
        val pl = project(Vec3(-halfWidth * 0.88f, centerY, centerZ))
        val pr = project(Vec3(halfWidth * 0.88f, centerY, centerZ))
        drawList.add(CircleItem(pl.screen, plateR * scale * pl.persp, accent, depth = pl.z))
        drawList.add(CircleItem(pr.screen, plateR * scale * pr.persp, accent, depth = pr.z))
        drawList.add(CircleItem(pl.screen, plateR * 0.35f * scale * pl.persp, Color(0xFF10141A), depth = pl.z - 0.002f))
        drawList.add(CircleItem(pr.screen, plateR * 0.35f * scale * pr.persp, Color(0xFF10141A), depth = pr.z - 0.002f))
    }

    // Standard bilateral hip/shoulder offsets so 360° orbit clearly separates Left & Right!
    val hipW = 0.16f
    val shW = 0.24f

    when (type) {
        ExerciseAnimType.SQUAT -> {
            val hipY = lerp(0.95f, 0.48f, phase)
            val hipZ = lerp(-0.04f, -0.34f, phase)
            val shY = lerp(1.56f, 1.06f, phase)
            val shZ = lerp(0.02f, 0.08f, phase)
            val kneeY = lerp(0.50f, 0.46f, phase)
            val kneeZ = lerp(0.02f, 0.30f, phase)
            val kneeSpread = lerp(0.18f, 0.26f, phase)

            val footL = Vec3(-0.20f, 0.02f, 0f)
            val footR = Vec3(0.20f, 0.02f, 0f)
            val kneeL = Vec3(-kneeSpread, kneeY, kneeZ)
            val kneeR = Vec3(kneeSpread, kneeY, kneeZ)
            val hipL = Vec3(-hipW, hipY, hipZ)
            val hipR = Vec3(hipW, hipY, hipZ)
            val hipC = Vec3(0f, hipY, hipZ)
            val shC = Vec3(0f, shY, shZ)
            val shL = Vec3(-shW, shY, shZ)
            val shR = Vec3(shW, shY, shZ)
            val elbowL = Vec3(-shW - 0.14f, shY - 0.24f, shZ - 0.06f)
            val elbowR = Vec3(shW + 0.14f, shY - 0.24f, shZ - 0.06f)
            val handL = Vec3(-shW - 0.16f, shY + 0.02f, shZ - 0.04f)
            val handR = Vec3(shW + 0.16f, shY + 0.02f, shZ - 0.04f)

            seg(Vec3(0f, 1.56f, -0.58f), Vec3(0f, 0.85f, -0.58f), accent.copy(alpha = 0.4f * glow), 3f, dashed = true)
            seg(footL, kneeL, accent)
            seg(kneeL, hipL, accent)
            seg(footR, kneeR, accent)
            seg(kneeR, hipR, accent)
            seg(hipL, hipR, bodyColor, baseBodyW * 0.85f)
            seg(hipC, shC, bodyColor, baseBodyW)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, elbowL, dimLimb)
            seg(elbowL, handL, dimLimb)
            seg(shR, elbowR, dimLimb)
            seg(elbowR, handR, dimLimb)
            barbell(shY + 0.03f, shZ - 0.05f, halfWidth = 0.72f, plateR = 0.16f)
            head(Vec3(0f, shY + 0.22f, shZ + 0.03f))
            joint(kneeL, true); joint(kneeR, true)
            joint(hipC, true)
        }

        ExerciseAnimType.DEADLIFT -> {
            val hipY = lerp(0.95f, 0.82f, phase)
            val hipZ = lerp(-0.04f, -0.42f, phase)
            val shY = lerp(1.56f, 1.04f, phase)
            val shZ = lerp(0.02f, 0.34f, phase)
            val kneeY = lerp(0.49f, 0.44f, phase)
            val kneeZ = lerp(0.02f, 0.12f, phase)
            val handY = lerp(0.84f, 0.24f, phase)
            val handZ = lerp(0.10f, 0.32f, phase)

            val footL = Vec3(-0.18f, 0.02f, 0f)
            val footR = Vec3(0.18f, 0.02f, 0f)
            val kneeL = Vec3(-0.18f, kneeY, kneeZ)
            val kneeR = Vec3(0.18f, kneeY, kneeZ)
            val hipL = Vec3(-hipW, hipY, hipZ)
            val hipR = Vec3(hipW, hipY, hipZ)
            val hipC = Vec3(0f, hipY, hipZ)
            val shC = Vec3(0f, shY, shZ)
            val shL = Vec3(-shW, shY, shZ)
            val shR = Vec3(shW, shY, shZ)
            val handL = Vec3(-0.28f, handY, handZ)
            val handR = Vec3(0.28f, handY, handZ)

            seg(footL, kneeL, bodyColor); seg(kneeL, hipL, accent)
            seg(footR, kneeR, bodyColor); seg(kneeR, hipR, accent)
            seg(hipL, hipR, accent, baseBodyW * 0.85f)
            seg(hipC, shC, accent, baseBodyW)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, handL, bodyColor); seg(shR, handR, bodyColor)
            barbell(handY, handZ, halfWidth = 0.72f, plateR = 0.17f)
            head(Vec3(0f, shY + lerp(0.22f, 0.08f, phase), shZ + lerp(0.02f, 0.16f, phase)))
            joint(hipC, true)
        }

        ExerciseAnimType.PUSH_UP -> {
            val drop = phase * 0.38f
            val shY = 0.70f - drop
            val hipY = 0.56f - drop * 0.55f
            val handL = Vec3(-0.32f, 0.02f, 0.50f)
            val handR = Vec3(0.32f, 0.02f, 0.50f)
            val footL = Vec3(-0.15f, 0.04f, -0.82f)
            val footR = Vec3(0.15f, 0.04f, -0.82f)
            val shL = Vec3(-shW, shY, 0.48f)
            val shR = Vec3(shW, shY, 0.48f)
            val hipL = Vec3(-hipW, hipY, -0.18f)
            val hipR = Vec3(hipW, hipY, -0.18f)
            val elbowL = Vec3(-shW - lerp(0.04f, 0.22f, phase), lerp(0.36f, 0.20f, phase), 0.36f)
            val elbowR = Vec3(shW + lerp(0.04f, 0.22f, phase), lerp(0.36f, 0.20f, phase), 0.36f)

            seg(footL, hipL, bodyColor); seg(footR, hipR, bodyColor)
            seg(Vec3(0f, hipY, -0.18f), Vec3(0f, shY, 0.48f), accent, baseBodyW)
            seg(hipL, hipR, bodyColor, baseBodyW * 0.8f)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, elbowL, accent); seg(elbowL, handL, bodyColor)
            seg(shR, elbowR, accent); seg(elbowR, handR, bodyColor)
            head(Vec3(0f, shY + 0.05f, 0.72f))
            joint(shL, true); joint(shR, true)
            joint(elbowL, true); joint(elbowR, true)
        }

        ExerciseAnimType.BENCH_PRESS -> {
            val benchY = 0.44f
            // Bench 3D frame
            seg(Vec3(-0.16f, benchY, -0.58f), Vec3(-0.16f, benchY, 0.58f), equipColor, baseBodyW * 0.9f)
            seg(Vec3(0.16f, benchY, -0.58f), Vec3(0.16f, benchY, 0.58f), equipColor, baseBodyW * 0.9f)
            seg(Vec3(0f, benchY, -0.46f), Vec3(0f, 0f, -0.46f), equipColor, baseLimbW)
            seg(Vec3(0f, benchY, 0.46f), Vec3(0f, 0f, 0.46f), equipColor, baseLimbW)

            val handY = lerp(1.36f, 0.72f, phase)
            val elbowY = lerp(0.94f, 0.44f, phase)
            val elbowSpread = lerp(0.34f, 0.46f, phase)

            val shL = Vec3(-shW, benchY + 0.08f, 0.34f)
            val shR = Vec3(shW, benchY + 0.08f, 0.34f)
            val handL = Vec3(-0.28f, handY, 0.32f)
            val handR = Vec3(0.28f, handY, 0.32f)
            val elbowL = Vec3(-elbowSpread, elbowY, 0.28f)
            val elbowR = Vec3(elbowSpread, elbowY, 0.28f)

            seg(Vec3(-0.20f, 0.02f, -0.60f), Vec3(-0.20f, benchY + 0.06f, -0.56f), dimLimb)
            seg(Vec3(0.20f, 0.02f, -0.60f), Vec3(0.20f, benchY + 0.06f, -0.56f), dimLimb)
            seg(Vec3(-0.20f, benchY + 0.06f, -0.56f), Vec3(-hipW, benchY + 0.08f, -0.18f), dimLimb)
            seg(Vec3(0.20f, benchY + 0.06f, -0.56f), Vec3(hipW, benchY + 0.08f, -0.18f), dimLimb)
            seg(Vec3(0f, benchY + 0.08f, -0.18f), Vec3(0f, benchY + 0.08f, 0.34f), accent, baseBodyW)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, elbowL, bodyColor); seg(elbowL, handL, accent)
            seg(shR, elbowR, bodyColor); seg(elbowR, handR, accent)
            dumbbell(handL); dumbbell(handR)
            head(Vec3(0f, benchY + 0.14f, 0.62f))
            joint(shL, true); joint(shR, true)
        }

        ExerciseAnimType.PULL_UP -> {
            val barY = 1.88f
            seg(Vec3(-0.68f, barY, 0f), Vec3(0.68f, barY, 0f), equipColor, baseLimbW * 0.8f)
            seg(Vec3(-0.68f, barY, 0f), Vec3(-0.68f, 0f, 0f), equipColor, baseLimbW * 0.6f)
            seg(Vec3(0.68f, barY, 0f), Vec3(0.68f, 0f, 0f), equipColor, baseLimbW * 0.6f)

            val lift = (1f - phase) * 0.56f
            val shY = 1.12f + lift
            val hipY = shY - 0.56f
            val shL = Vec3(-shW, shY, 0f)
            val shR = Vec3(shW, shY, 0f)
            val handL = Vec3(-0.36f, barY, 0f)
            val handR = Vec3(0.36f, barY, 0f)
            val elbowL = Vec3(-lerp(0.32f, 0.48f, 1f - phase), lerp(1.52f, shY - 0.06f, 1f - phase), 0.08f)
            val elbowR = Vec3(lerp(0.32f, 0.48f, 1f - phase), elbowL.y, 0.08f)

            seg(Vec3(-0.16f, hipY, 0f), Vec3(-0.14f, hipY - 0.42f, 0.06f), dimLimb)
            seg(Vec3(0.16f, hipY, 0f), Vec3(0.14f, hipY - 0.42f, 0.06f), dimLimb)
            seg(Vec3(0f, hipY, 0f), Vec3(0f, shY, 0f), accent, baseBodyW)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, elbowL, accent); seg(elbowL, handL, bodyColor)
            seg(shR, elbowR, accent); seg(elbowR, handR, bodyColor)
            head(Vec3(0f, shY + 0.22f, 0f))
            joint(shL, true); joint(shR, true)
        }

        ExerciseAnimType.ROW -> {
            val handY = lerp(0.42f, 0.90f, phase)
            val elbowY = lerp(0.80f, 1.24f, phase)
            val hipC = Vec3(0f, 0.88f, -0.32f)
            val shC = Vec3(0f, 1.18f, 0.34f)
            val shL = Vec3(-shW, 1.18f, 0.34f)
            val shR = Vec3(shW, 1.18f, 0.34f)
            val handL = Vec3(-0.26f, handY, lerp(0.34f, 0.08f, phase))
            val handR = Vec3(0.26f, handY, lerp(0.34f, 0.08f, phase))
            val elbowL = Vec3(-0.32f, elbowY, lerp(0.32f, -0.04f, phase))
            val elbowR = Vec3(0.32f, elbowY, lerp(0.32f, -0.04f, phase))

            seg(Vec3(-0.18f, 0.02f, -0.08f), Vec3(-0.18f, 0.48f, -0.04f), bodyColor)
            seg(Vec3(0.18f, 0.02f, -0.08f), Vec3(0.18f, 0.48f, -0.04f), bodyColor)
            seg(Vec3(-0.18f, 0.48f, -0.04f), Vec3(-hipW, 0.88f, -0.32f), bodyColor)
            seg(Vec3(0.18f, 0.48f, -0.04f), Vec3(hipW, 0.88f, -0.32f), bodyColor)
            seg(hipC, shC, accent, baseBodyW)
            seg(shL, shR, bodyColor, baseBodyW * 0.8f)
            seg(shL, elbowL, accent); seg(elbowL, handL, bodyColor)
            seg(shR, elbowR, accent); seg(elbowR, handR, bodyColor)
            dumbbell(handL); dumbbell(handR)
            head(Vec3(0f, 1.32f, 0.56f))
            joint(elbowL, true); joint(elbowR, true)
        }

        ExerciseAnimType.INVERTED_ROW -> {
            val barY = 0.96f
            val barZ = 0.44f
            seg(Vec3(-0.56f, barY, barZ), Vec3(0.56f, barY, barZ), equipColor, baseLimbW * 0.8f)
            seg(Vec3(-0.56f, barY, barZ), Vec3(-0.56f, 0f, barZ), equipColor, baseLimbW * 0.6f)
            seg(Vec3(0.56f, barY, barZ), Vec3(0.56f, 0f, barZ), equipColor, baseLimbW * 0.6f)

            val lift = phase * 0.42f
            val shY = 0.46f + lift * 0.82f
            val hipY = 0.30f + lift * 0.42f
            seg(Vec3(-0.16f, 0.02f, -0.82f), Vec3(-hipW, hipY, -0.18f), bodyColor)
            seg(Vec3(0.16f, 0.02f, -0.82f), Vec3(hipW, hipY, -0.18f), bodyColor)
            seg(Vec3(0f, hipY, -0.18f), Vec3(0f, shY, 0.40f), accent, baseBodyW)
            seg(Vec3(-shW, shY, 0.40f), Vec3(-0.30f, barY, barZ), accent)
            seg(Vec3(shW, shY, 0.40f), Vec3(0.30f, barY, barZ), accent)
            head(Vec3(0f, shY + 0.08f, 0.62f))
            joint(Vec3(0f, shY, 0.40f), true)
        }

        ExerciseAnimType.LUNGE -> {
            val hipY = lerp(0.95f, 0.56f, phase)
            val shY = hipY + 0.58f
            val hipC = Vec3(0f, hipY, 0f)
            val shC = Vec3(0f, shY, 0.04f)
            val frontFoot = Vec3(0.18f, 0.02f, 0.42f)
            val frontKnee = Vec3(0.18f, lerp(0.48f, 0.46f, phase), lerp(0.28f, 0.42f, phase))
            val backFoot = Vec3(-0.18f, 0.02f, -0.46f)
            val backKnee = Vec3(-0.18f, lerp(0.48f, 0.12f, phase), lerp(-0.26f, -0.20f, phase))

            seg(backFoot, backKnee, dimLimb); seg(backKnee, Vec3(-hipW, hipY, 0f), dimLimb)
            seg(frontFoot, frontKnee, accent); seg(frontKnee, Vec3(hipW, hipY, 0f), accent)
            seg(hipC, shC, bodyColor, baseBodyW)
            seg(Vec3(-shW, shY, 0.04f), Vec3(-shW - 0.06f, shY - 0.44f, 0.04f), bodyColor)
            seg(Vec3(shW, shY, 0.04f), Vec3(shW + 0.06f, shY - 0.44f, 0.04f), bodyColor)
            head(Vec3(0f, shY + 0.22f, 0.06f))
            joint(frontKnee, true); joint(hipC, true)
        }

        ExerciseAnimType.OVERHEAD_PRESS -> {
            val handY = lerp(1.98f, 1.48f, phase)
            val elbowY = lerp(1.70f, 1.26f, phase)
            val shY = 1.44f
            seg(Vec3(-0.18f, 0.02f, 0f), Vec3(-hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0.18f, 0.02f, 0f), Vec3(hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0f, 0.88f, 0f), Vec3(0f, shY, 0f), bodyColor, baseBodyW)
            seg(Vec3(-shW, shY, 0f), Vec3(shW, shY, 0f), bodyColor, baseBodyW * 0.8f)
            val handL = Vec3(-0.34f, handY, 0.04f)
            val handR = Vec3(0.34f, handY, 0.04f)
            val elbowL = Vec3(-0.44f, elbowY, 0.08f)
            val elbowR = Vec3(0.44f, elbowY, 0.08f)
            seg(Vec3(-shW, shY, 0f), elbowL, accent); seg(elbowL, handL, accent)
            seg(Vec3(shW, shY, 0f), elbowR, accent); seg(elbowR, handR, accent)
            dumbbell(handL); dumbbell(handR)
            head(Vec3(0f, shY + 0.22f, 0f))
            joint(Vec3(-shW, shY, 0f), true); joint(Vec3(shW, shY, 0f), true)
        }

        ExerciseAnimType.LATERAL_RAISE -> {
            val angle = lerp(0.18f, 1.48f, phase)
            val shY = 1.44f
            val armLen = 0.62f
            val handL = Vec3(-shW - sin(angle) * armLen, shY - cos(angle) * armLen, 0.04f)
            val handR = Vec3(shW + sin(angle) * armLen, shY - cos(angle) * armLen, 0.04f)
            seg(Vec3(-0.18f, 0.02f, 0f), Vec3(-hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0.18f, 0.02f, 0f), Vec3(hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0f, 0.88f, 0f), Vec3(0f, shY, 0f), bodyColor, baseBodyW)
            seg(Vec3(-shW, shY, 0f), Vec3(shW, shY, 0f), bodyColor, baseBodyW * 0.8f)
            seg(Vec3(-shW, shY, 0f), handL, accent); seg(Vec3(shW, shY, 0f), handR, accent)
            dumbbell(handL); dumbbell(handR)
            head(Vec3(0f, shY + 0.22f, 0f))
            joint(Vec3(-shW, shY, 0f), true); joint(Vec3(shW, shY, 0f), true)
        }

        ExerciseAnimType.BICEP_CURL -> {
            val shY = 1.44f
            val curl = lerp(-0.20f, 1.75f, phase)
            val elL = Vec3(-shW - 0.04f, shY - 0.34f, 0.02f)
            val elR = Vec3(shW + 0.04f, shY - 0.34f, 0.02f)
            val handL = Vec3(elL.x, elL.y + sin(curl) * 0.34f, elL.z + cos(curl) * 0.34f)
            val handR = Vec3(elR.x, elR.y + sin(curl) * 0.34f, elR.z + cos(curl) * 0.34f)
            seg(Vec3(-0.16f, 0.02f, 0f), Vec3(-hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0.16f, 0.02f, 0f), Vec3(hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0f, 0.88f, 0f), Vec3(0f, shY, 0f), bodyColor, baseBodyW)
            seg(Vec3(-shW, shY, 0f), elL, bodyColor); seg(elL, handL, accent)
            seg(Vec3(shW, shY, 0f), elR, bodyColor); seg(elR, handR, accent)
            dumbbell(handL); dumbbell(handR)
            head(Vec3(0f, shY + 0.22f, 0f))
            joint(elL, true); joint(elR, true)
        }

        ExerciseAnimType.TRICEP_DIP -> {
            val boxY = 0.50f
            seg(Vec3(-0.32f, boxY, -0.46f), Vec3(0.32f, boxY, -0.46f), equipColor, baseBodyW * 1.1f)
            seg(Vec3(-0.28f, boxY, -0.46f), Vec3(-0.28f, 0f, -0.46f), equipColor, baseLimbW)
            seg(Vec3(0.28f, boxY, -0.46f), Vec3(0.28f, 0f, -0.46f), equipColor, baseLimbW)

            val drop = phase * 0.32f
            val shY = boxY + 0.44f - drop
            val hipY = boxY + 0.04f - drop
            seg(Vec3(-0.16f, 0.02f, 0.58f), Vec3(-hipW, hipY, 0.04f), dimLimb)
            seg(Vec3(0.16f, 0.02f, 0.58f), Vec3(hipW, hipY, 0.04f), dimLimb)
            seg(Vec3(0f, hipY, 0.04f), Vec3(0f, shY, -0.14f), bodyColor, baseBodyW)
            val handL = Vec3(-0.26f, boxY, -0.38f)
            val handR = Vec3(0.26f, boxY, -0.38f)
            val elL = Vec3(-0.30f, lerp(boxY + 0.24f, boxY + 0.06f, phase), -0.44f)
            val elR = Vec3(0.30f, elL.y, -0.44f)
            seg(Vec3(-shW, shY, -0.14f), elL, accent); seg(elL, handL, accent)
            seg(Vec3(shW, shY, -0.14f), elR, accent); seg(elR, handR, accent)
            head(Vec3(0f, shY + 0.22f, -0.12f))
            joint(elL, true); joint(elR, true)
        }

        ExerciseAnimType.PLANK -> {
            val breathe = sin(cycle * 2f * PI.toFloat()) * 0.03f
            val shY = 0.50f + breathe
            val hipY = 0.44f + breathe
            seg(Vec3(-0.15f, 0.04f, -0.82f), Vec3(-hipW, hipY, -0.16f), bodyColor)
            seg(Vec3(0.15f, 0.04f, -0.82f), Vec3(hipW, hipY, -0.16f), bodyColor)
            seg(Vec3(0f, hipY, -0.16f), Vec3(0f, shY, 0.46f), accent, baseBodyW)
            seg(Vec3(-shW, shY, 0.46f), Vec3(-shW, 0.04f, 0.48f), accent)
            seg(Vec3(shW, shY, 0.46f), Vec3(shW, 0.04f, 0.48f), accent)
            seg(Vec3(-shW, 0.04f, 0.48f), Vec3(-shW, 0.04f, 0.72f), bodyColor)
            seg(Vec3(shW, 0.04f, 0.48f), Vec3(shW, 0.04f, 0.72f), bodyColor)
            head(Vec3(0f, shY + 0.06f, 0.72f))
            joint(Vec3(0f, hipY, -0.16f), true); joint(Vec3(0f, shY, 0.46f), true)
        }

        ExerciseAnimType.HANGING_KNEE_RAISE -> {
            val barY = 1.90f
            seg(Vec3(-0.62f, barY, 0f), Vec3(0.62f, barY, 0f), equipColor, baseLimbW * 0.8f)
            seg(Vec3(-0.62f, barY, 0f), Vec3(-0.62f, 0f, 0f), equipColor, baseLimbW * 0.6f)
            seg(Vec3(0.62f, barY, 0f), Vec3(0.62f, 0f, 0f), equipColor, baseLimbW * 0.6f)

            seg(Vec3(-0.26f, barY, 0f), Vec3(-shW, 1.38f, 0f), bodyColor)
            seg(Vec3(0.26f, barY, 0f), Vec3(shW, 1.38f, 0f), bodyColor)
            seg(Vec3(0f, 1.38f, 0f), Vec3(0f, 0.82f, 0f), accent, baseBodyW)
            val kY = lerp(0.42f, 1.02f, phase)
            val kZ = lerp(0.02f, 0.42f, phase)
            seg(Vec3(-hipW, 0.82f, 0f), Vec3(-hipW, kY, kZ), accent)
            seg(Vec3(hipW, 0.82f, 0f), Vec3(hipW, kY, kZ), accent)
            seg(Vec3(-hipW, kY, kZ), Vec3(-hipW, kY - 0.34f, lerp(0f, 0.28f, phase)), bodyColor)
            seg(Vec3(hipW, kY, kZ), Vec3(hipW, kY - 0.34f, lerp(0f, 0.28f, phase)), bodyColor)
            head(Vec3(0f, 1.60f, 0f))
            joint(Vec3(0f, 0.82f, 0f), true)
        }

        ExerciseAnimType.GLUTE_BRIDGE -> {
            val hipY = lerp(0.08f, 0.56f, phase)
            seg(Vec3(-0.18f, 0.02f, 0.52f), Vec3(-0.18f, 0.52f, 0.32f), bodyColor)
            seg(Vec3(0.18f, 0.02f, 0.52f), Vec3(0.18f, 0.52f, 0.32f), bodyColor)
            seg(Vec3(-0.18f, 0.52f, 0.32f), Vec3(-hipW, hipY, -0.04f), accent)
            seg(Vec3(0.18f, 0.52f, 0.32f), Vec3(hipW, hipY, -0.04f), accent)
            seg(Vec3(0f, hipY, -0.04f), Vec3(0f, 0.10f, -0.56f), accent, baseBodyW)
            head(Vec3(0f, 0.14f, -0.78f))
            joint(Vec3(0f, hipY, -0.04f), true)
        }

        ExerciseAnimType.MOUNTAIN_CLIMBER -> {
            val shY = 0.62f
            val hipY = 0.52f
            val kAZ = lerp(-0.40f, 0.22f, phase)
            val kBZ = lerp(0.22f, -0.40f, phase)
            val fAZ = lerp(-0.80f, 0.06f, phase)
            val fBZ = lerp(0.06f, -0.80f, phase)

            seg(Vec3(-shW, shY, 0.48f), Vec3(-shW, 0.02f, 0.50f), bodyColor)
            seg(Vec3(shW, shY, 0.48f), Vec3(shW, 0.02f, 0.50f), bodyColor)
            seg(Vec3(0f, hipY, -0.18f), Vec3(0f, shY, 0.48f), bodyColor, baseBodyW)
            seg(Vec3(-hipW, hipY, -0.18f), Vec3(-hipW, 0.28f, kAZ), accent)
            seg(Vec3(-hipW, 0.28f, kAZ), Vec3(-hipW, 0.04f, fAZ), accent)
            seg(Vec3(hipW, hipY, -0.18f), Vec3(hipW, 0.28f, kBZ), dimLimb)
            seg(Vec3(hipW, 0.28f, kBZ), Vec3(hipW, 0.04f, fBZ), dimLimb)
            head(Vec3(0f, shY + 0.06f, 0.72f))
            joint(Vec3(-hipW, 0.28f, kAZ), true)
        }

        ExerciseAnimType.BURPEE -> {
            val hip = lerp3(Vec3(0f, 1.06f, 0f), Vec3(0f, 0.38f, -0.18f), phase)
            val sh = lerp3(Vec3(0f, 1.66f, 0f), Vec3(0f, 0.44f, 0.48f), phase)
            val footZ = lerp(0f, -0.80f, phase)
            val footY = lerp(0.24f, 0.04f, phase)
            val handY = lerp(sh.y + 0.52f, 0.02f, phase)
            val handZ = lerp(0f, 0.52f, phase)
            seg(Vec3(-0.18f, footY, footZ), Vec3(-hipW, hip.y, hip.z), accent)
            seg(Vec3(0.18f, footY, footZ), Vec3(hipW, hip.y, hip.z), accent)
            seg(hip, sh, accent, baseBodyW)
            seg(Vec3(-shW, sh.y, sh.z), Vec3(-shW, handY, handZ), bodyColor)
            seg(Vec3(shW, sh.y, sh.z), Vec3(shW, handY, handZ), bodyColor)
            head(Vec3(0f, sh.y + lerp(0.22f, 0.08f, phase), sh.z + lerp(0f, 0.20f, phase)))
            joint(hip, true)
        }

        ExerciseAnimType.HIP_FLEXOR_STRETCH -> {
            val g = phase * 0.14f
            seg(Vec3(-0.16f, 0.04f, -0.68f), Vec3(-0.16f, 0.04f, -0.32f), dimLimb)
            seg(Vec3(-0.16f, 0.04f, -0.32f), Vec3(-hipW, 0.56f, -0.06f + g), accent)
            seg(Vec3(0.16f, 0.02f, 0.50f), Vec3(0.16f, 0.52f, 0.40f + g * 0.4f), bodyColor)
            seg(Vec3(0.16f, 0.52f, 0.40f + g * 0.4f), Vec3(hipW, 0.56f, -0.06f + g), bodyColor)
            seg(Vec3(0f, 0.56f, -0.06f + g), Vec3(0f, 1.14f, g), bodyColor, baseBodyW)
            head(Vec3(0f, 1.36f, g))
            joint(Vec3(0f, 0.56f, -0.06f + g), true)
        }

        ExerciseAnimType.CAT_COW -> {
            val midY = lerp(0.38f, 0.88f, phase)
            val hip = Vec3(0f, 0.56f, -0.38f)
            val mid = Vec3(0f, midY, 0.02f)
            val sh = Vec3(0f, 0.58f, 0.42f)
            seg(Vec3(-0.16f, 0.04f, -0.40f), Vec3(-0.16f, 0.56f, -0.38f), bodyColor)
            seg(Vec3(0.16f, 0.04f, -0.40f), Vec3(0.16f, 0.56f, -0.38f), bodyColor)
            seg(Vec3(-0.20f, 0.04f, 0.44f), Vec3(-0.20f, 0.58f, 0.42f), bodyColor)
            seg(Vec3(0.20f, 0.04f, 0.44f), Vec3(0.20f, 0.58f, 0.42f), bodyColor)
            seg(hip, mid, accent, baseBodyW)
            seg(mid, sh, accent, baseBodyW)
            head(Vec3(0f, lerp(0.72f, 0.44f, phase), 0.64f))
            joint(mid, true)
        }

        ExerciseAnimType.FARMERS_CARRY -> {
            val swing = sin(cycle * 2f * PI.toFloat()) * 0.24f
            seg(Vec3(-0.18f, 0.02f, swing), Vec3(-hipW, 0.88f, 0f), bodyColor)
            seg(Vec3(0.18f, 0.02f, -swing), Vec3(hipW, 0.88f, 0f), dimLimb)
            seg(Vec3(0f, 0.88f, 0f), Vec3(0f, 1.44f, 0f), accent, baseBodyW)
            seg(Vec3(-shW, 1.44f, 0f), Vec3(-shW - 0.10f, 0.72f, -swing * 0.35f), bodyColor)
            seg(Vec3(shW, 1.44f, 0f), Vec3(shW + 0.10f, 0.72f, swing * 0.35f), bodyColor)
            dumbbell(Vec3(-shW - 0.10f, 0.72f, -swing * 0.35f), 0.09f)
            dumbbell(Vec3(shW + 0.10f, 0.72f, swing * 0.35f), 0.09f)
            head(Vec3(0f, 1.66f, 0f))
            joint(Vec3(0f, 1.44f, 0f), true)
        }
    }

    // Painter's algorithm: farthest depth drawn first so closer limbs naturally overlap farther ones
    drawList.sortByDescending { it.depth }

    for (item in drawList) {
        when (item) {
            is LineItem -> drawLine(
                color = item.color,
                start = item.a,
                end = item.b,
                strokeWidth = item.width,
                cap = StrokeCap.Round,
                pathEffect = if (item.dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
            )
            is CircleItem -> if (item.strokeWidth > 0f) {
                drawCircle(item.color, radius = item.radius, center = item.center, style = Stroke(width = item.strokeWidth))
            } else {
                drawCircle(item.color, radius = item.radius, center = item.center)
            }
            is RingItem -> {
                drawCircle(item.color.copy(alpha = 0.25f * glow), radius = item.glowRadius, center = item.center)
                drawCircle(item.color, radius = item.radius, center = item.center)
            }
        }
    }
}
