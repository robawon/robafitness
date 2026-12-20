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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ExerciseDefinition
import com.example.ui.theme.ElectricGreen
import kotlin.math.PI
import kotlin.math.cos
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

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun lerpPt(a: Offset, b: Offset, t: Float): Offset = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

/**
 * Interactive animated "video simulation" player for any exercise.
 * Renders a smooth biomechanical stick/capsule figure with highlighted active muscles,
 * equipment geometry, motion path arcs, live rep counting, speed selector, and phase scrubber.
 */
@Composable
fun ExerciseSimulationPlayer(
    exerciseName: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    height: Dp = 175.dp,
    compact: Boolean = false,
    autoPlay: Boolean = true,
    onExpand: (() -> Unit)? = null
) {
    val meta = remember(exerciseName, muscleGroup) { resolveExerciseSimMeta(exerciseName, muscleGroup) }
    var isPlaying by remember { mutableStateOf(autoPlay) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var rawTime by remember { mutableFloatStateOf(0f) }
    var repCount by remember { mutableIntStateOf(0) }
    var lastCycle by remember { mutableIntStateOf(0) }

    val cycleDurationSec = when (meta.type) {
        ExerciseAnimType.MOUNTAIN_CLIMBER -> 1.15f
        ExerciseAnimType.BURPEE -> 2.8f
        ExerciseAnimType.PLANK, ExerciseAnimType.HIP_FLEXOR_STRETCH -> 3.6f
        ExerciseAnimType.CAT_COW -> 3.8f
        else -> 2.6f
    }

    LaunchedEffect(isPlaying, speed, cycleDurationSec) {
        if (!isPlaying) return@LaunchedEffect
        var prevNanos = withFrameNanos { it }
        while (isPlaying) {
            val now = withFrameNanos { it }
            val dt = ((now - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            prevNanos = now
            rawTime += dt * speed
            val currentCycle = (rawTime / cycleDurationSec).toInt()
            if (currentCycle > lastCycle) {
                repCount += (currentCycle - lastCycle)
                lastCycle = currentCycle
            }
        }
    }

    val cycleProgress = (rawTime % cycleDurationSec) / cycleDurationSec
    // Smooth sinusoidal ease: 0 -> 1 -> 0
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
                .clickable { isPlaying = !isPlaying }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawExerciseScene(
                    type = meta.type,
                    phase = repPhase,
                    cycle = cycleProgress,
                    accent = ElectricGreen,
                    glow = glowPulse
                )
            }

            // Top-left live indicator + tempo badge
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
                            text = if (isPlaying) "DEMO • ${meta.tempoLabel}" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                if (!compact) {
                    Surface(
                        color = Color(0xAA11151B),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = meta.equipmentLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

            // Bottom subtle gradient overlay with dynamic form cue
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD0D1015)))
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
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

        // Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            ) {
                IconButton(onClick = { isPlaying = !isPlaying }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause simulation" else "Play simulation",
                        tint = ElectricGreen
                    )
                }
                Text(
                    text = if (compact) phaseLabel else meta.breathingCue,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAC3D0),
                    maxLines = 1
                )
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
                    height = 250.dp,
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

private fun DrawScope.drawExerciseScene(
    type: ExerciseAnimType,
    phase: Float,
    cycle: Float,
    accent: Color,
    glow: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val floorY = h * 0.80f

    // Subtle studio grid lines
    val gridColor = Color(0xFF1A2029)
    for (i in 1..4) {
        val y = h * (i / 5f)
        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
    }
    for (i in 1..5) {
        val x = w * (i / 6f)
        drawLine(gridColor, Offset(x, 0f), Offset(x, floorY), strokeWidth = 1f)
    }

    // Studio floor platform
    drawLine(Color(0xFF2D3645), Offset(w * 0.08f, floorY), Offset(w * 0.92f, floorY), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRect(
        brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.07f), Color.Transparent)),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY)
    )

    val unit = minOf(w, h) * 0.36f
    val bodyStroke = unit * 0.145f
    val limbStroke = unit * 0.115f
    val headRadius = unit * 0.145f
    val bodyColor = Color(0xFFE7ECF3)
    val dimLimb = Color(0xFF9AA7B8)
    val equipColor = Color(0xFF5D6B80)

    fun limb(a: Offset, b: Offset, color: Color = bodyColor, width: Float = limbStroke) {
        drawLine(color, a, b, strokeWidth = width, cap = StrokeCap.Round)
    }

    fun joint(p: Offset, active: Boolean = false) {
        if (active) {
            drawCircle(accent.copy(alpha = 0.28f * glow), radius = bodyStroke * 1.15f, center = p)
            drawCircle(accent, radius = bodyStroke * 0.42f, center = p)
        } else {
            drawCircle(Color(0xFF151920), radius = bodyStroke * 0.30f, center = p)
        }
    }

    fun drawHead(center: Offset) {
        drawCircle(bodyColor, radius = headRadius, center = center)
        drawCircle(accent.copy(alpha = 0.22f), radius = headRadius * 1.2f, center = center, style = Stroke(width = 2f))
    }

    fun drawDumbbell(p: Offset, r: Float = unit * 0.09f) {
        drawLine(equipColor, Offset(p.x - r * 0.9f, p.y), Offset(p.x + r * 0.9f, p.y), strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(accent.copy(alpha = 0.9f), radius = r * 0.58f, center = Offset(p.x - r * 0.8f, p.y))
        drawCircle(accent.copy(alpha = 0.9f), radius = r * 0.58f, center = Offset(p.x + r * 0.8f, p.y))
    }

    fun drawMotionArrow(from: Offset, to: Offset) {
        drawLine(
            color = accent.copy(alpha = 0.45f * glow),
            start = from,
            end = to,
            strokeWidth = 2.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )
    }

    when (type) {
        ExerciseAnimType.SQUAT -> {
            val foot = Offset(cx - unit * 0.06f, floorY)
            val knee = lerpPt(Offset(cx + unit * 0.02f, floorY - unit * 0.52f), Offset(cx + unit * 0.30f, floorY - unit * 0.44f), phase)
            val hip = lerpPt(Offset(cx - unit * 0.05f, floorY - unit * 0.98f), Offset(cx - unit * 0.32f, floorY - unit * 0.48f), phase)
            val shoulder = lerpPt(Offset(cx + unit * 0.04f, floorY - unit * 1.56f), Offset(cx + unit * 0.06f, floorY - unit * 1.06f), phase)
            val head = Offset(shoulder.x + unit * 0.04f, shoulder.y - headRadius * 1.35f)
            val barLeft = Offset(shoulder.x - unit * 0.42f, shoulder.y - unit * 0.06f)
            val barRight = Offset(shoulder.x + unit * 0.38f, shoulder.y - unit * 0.06f)

            drawMotionArrow(Offset(cx - unit * 0.52f, floorY - unit * 1.55f), Offset(cx - unit * 0.52f, floorY - unit * 0.80f))
            // Back leg (subtle)
            limb(Offset(foot.x - 10f, foot.y), Offset(knee.x - 10f, knee.y), dimLimb)
            limb(Offset(knee.x - 10f, knee.y), hip, dimLimb)
            // Front leg
            limb(foot, knee, accent)
            limb(knee, hip, accent)
            // Torso & head
            limb(hip, shoulder, bodyColor, bodyStroke)
            drawHead(head)
            // Barbell
            drawLine(equipColor, barLeft, barRight, strokeWidth = 6f, cap = StrokeCap.Round)
            drawCircle(accent, radius = unit * 0.14f, center = barLeft)
            drawCircle(accent, radius = unit * 0.14f, center = barRight)
            joint(hip, true)
            joint(knee, true)
        }

        ExerciseAnimType.DEADLIFT -> {
            val foot = Offset(cx, floorY)
            val knee = lerpPt(Offset(cx + unit * 0.02f, floorY - unit * 0.50f), Offset(cx + unit * 0.12f, floorY - unit * 0.44f), phase)
            val hip = lerpPt(Offset(cx - unit * 0.04f, floorY - unit * 0.96f), Offset(cx - unit * 0.42f, floorY - unit * 0.82f), phase)
            val shoulder = lerpPt(Offset(cx + unit * 0.02f, floorY - unit * 1.56f), Offset(cx + unit * 0.34f, floorY - unit * 1.06f), phase)
            val hand = lerpPt(Offset(cx + unit * 0.08f, floorY - unit * 0.86f), Offset(cx + unit * 0.32f, floorY - unit * 0.30f), phase)
            val head = Offset(shoulder.x + lerp(0.02f, 0.16f, phase) * unit, shoulder.y - lerp(0.20f, 0.08f, phase) * unit)

            drawMotionArrow(Offset(cx + unit * 0.56f, floorY - unit * 0.90f), Offset(cx + unit * 0.56f, floorY - unit * 0.25f))
            limb(foot, knee, bodyColor)
            limb(knee, hip, accent)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, hand, bodyColor)
            drawHead(head)
            drawLine(equipColor, Offset(hand.x - unit * 0.26f, hand.y), Offset(hand.x + unit * 0.26f, hand.y), strokeWidth = 6f, cap = StrokeCap.Round)
            drawCircle(accent, radius = unit * 0.15f, center = hand)
            joint(hip, true)
        }

        ExerciseAnimType.PUSH_UP -> {
            val foot = Offset(cx - unit * 0.86f, floorY - 4f)
            val hand = Offset(cx + unit * 0.56f, floorY - 4f)
            val drop = phase * unit * 0.42f
            val hip = Offset(cx - unit * 0.18f, floorY - unit * 0.58f + drop * 0.55f)
            val shoulder = Offset(cx + unit * 0.52f, floorY - unit * 0.72f + drop)
            val elbow = Offset(lerp(hand.x + unit * 0.02f, hand.x - unit * 0.16f, phase), lerp(floorY - unit * 0.38f, floorY - unit * 0.22f, phase))
            val head = Offset(shoulder.x + unit * 0.22f, shoulder.y - unit * 0.04f)

            drawMotionArrow(Offset(shoulder.x + unit * 0.44f, floorY - unit * 0.80f), Offset(shoulder.x + unit * 0.44f, floorY - unit * 0.28f))
            limb(foot, hip, bodyColor)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, elbow, accent)
            limb(elbow, hand, bodyColor)
            drawHead(head)
            joint(shoulder, true)
            joint(elbow, true)
        }

        ExerciseAnimType.BENCH_PRESS -> {
            val benchY = floorY - unit * 0.40f
            drawRect(equipColor, Offset(cx - unit * 0.72f, benchY), Size(unit * 1.44f, unit * 0.10f))
            drawLine(equipColor, Offset(cx - unit * 0.52f, benchY), Offset(cx - unit * 0.52f, floorY), strokeWidth = 8f)
            drawLine(equipColor, Offset(cx + unit * 0.52f, benchY), Offset(cx + unit * 0.52f, floorY), strokeWidth = 8f)

            val hip = Offset(cx - unit * 0.18f, benchY - 8f)
            val knee = Offset(cx - unit * 0.60f, benchY + unit * 0.02f)
            val foot = Offset(cx - unit * 0.64f, floorY)
            val shoulder = Offset(cx + unit * 0.38f, benchY - 10f)
            val head = Offset(cx + unit * 0.66f, benchY - 14f)
            val hand = Offset(shoulder.x - unit * 0.02f, lerp(benchY - unit * 0.92f, benchY - unit * 0.22f, phase))
            val elbow = Offset(shoulder.x - unit * 0.16f, lerp(benchY - unit * 0.48f, benchY + unit * 0.05f, phase))

            limb(foot, knee, dimLimb)
            limb(knee, hip, dimLimb)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, elbow, bodyColor)
            limb(elbow, hand, accent)
            drawHead(head)
            drawDumbbell(hand, unit * 0.13f)
            joint(shoulder, true)
        }

        ExerciseAnimType.PULL_UP -> {
            val barY = h * 0.14f
            drawLine(equipColor, Offset(w * 0.24f, barY), Offset(w * 0.76f, barY), strokeWidth = 7f, cap = StrokeCap.Round)
            val lift = (1f - phase) * unit * 0.55f
            val shoulder = Offset(cx, barY + unit * 0.78f - lift)
            val hip = Offset(cx, shoulder.y + unit * 0.62f)
            val knee = Offset(cx + unit * 0.06f, hip.y + unit * 0.42f)
            val foot = Offset(cx - unit * 0.08f, knee.y + unit * 0.34f)
            val handL = Offset(cx - unit * 0.34f, barY + 4f)
            val handR = Offset(cx + unit * 0.34f, barY + 4f)
            val elbowL = Offset(lerp(cx - unit * 0.26f, cx - unit * 0.48f, 1f - phase), lerp(barY + unit * 0.40f, shoulder.y + unit * 0.12f, 1f - phase))
            val elbowR = Offset(lerp(cx + unit * 0.26f, cx + unit * 0.48f, 1f - phase), elbowL.y)

            limb(hip, knee, dimLimb)
            limb(knee, foot, dimLimb)
            limb(hip, shoulder, accent, bodyStroke)
            limb(Offset(shoulder.x - 10f, shoulder.y), elbowL, accent)
            limb(elbowL, handL, bodyColor)
            limb(Offset(shoulder.x + 10f, shoulder.y), elbowR, accent)
            limb(elbowR, handR, bodyColor)
            drawHead(Offset(cx, shoulder.y - headRadius * 1.35f))
            joint(shoulder, true)
        }

        ExerciseAnimType.ROW -> {
            val foot = Offset(cx - unit * 0.10f, floorY)
            val knee = Offset(cx - unit * 0.02f, floorY - unit * 0.46f)
            val hip = Offset(cx - unit * 0.32f, floorY - unit * 0.90f)
            val shoulder = Offset(cx + unit * 0.36f, floorY - unit * 1.18f)
            val head = Offset(shoulder.x + unit * 0.18f, shoulder.y - unit * 0.12f)
            val hand = lerpPt(Offset(cx + unit * 0.38f, floorY - unit * 0.38f), Offset(cx + unit * 0.12f, floorY - unit * 0.88f), phase)
            val elbow = lerpPt(Offset(cx + unit * 0.38f, floorY - unit * 0.78f), Offset(cx - unit * 0.04f, floorY - unit * 1.24f), phase)

            limb(foot, knee, bodyColor)
            limb(knee, hip, bodyColor)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, elbow, accent)
            limb(elbow, hand, bodyColor)
            drawHead(head)
            drawDumbbell(hand)
            joint(elbow, true)
            joint(shoulder, true)
        }

        ExerciseAnimType.INVERTED_ROW -> {
            val barPos = Offset(cx + unit * 0.46f, floorY - unit * 0.92f)
            drawLine(equipColor, Offset(barPos.x, floorY), Offset(barPos.x, barPos.y - 16f), strokeWidth = 6f)
            drawCircle(accent, radius = 8f, center = barPos)
            val foot = Offset(cx - unit * 0.82f, floorY - 4f)
            val lift = phase * unit * 0.42f
            val hip = Offset(cx - unit * 0.16f, floorY - unit * 0.32f + (1f - phase) * -0.06f * unit + lift * 0.4f)
            val shoulder = Offset(cx + unit * 0.40f, floorY - unit * 0.46f + lift * 0.85f)
            val elbow = Offset(shoulder.x - unit * 0.16f, lerp(barPos.y + unit * 0.25f, shoulder.y - unit * 0.12f, phase))

            limb(foot, hip, bodyColor)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, elbow, accent)
            limb(elbow, barPos, bodyColor)
            drawHead(Offset(shoulder.x + unit * 0.20f, shoulder.y - unit * 0.08f))
            joint(shoulder, true)
        }

        ExerciseAnimType.LUNGE -> {
            val frontFoot = Offset(cx + unit * 0.36f, floorY)
            val backFoot = Offset(cx - unit * 0.48f, floorY)
            val hip = lerpPt(Offset(cx, floorY - unit * 0.96f), Offset(cx - unit * 0.04f, floorY - unit * 0.56f), phase)
            val frontKnee = lerpPt(Offset(cx + unit * 0.22f, floorY - unit * 0.48f), Offset(cx + unit * 0.36f, floorY - unit * 0.46f), phase)
            val backKnee = lerpPt(Offset(cx - unit * 0.28f, floorY - unit * 0.48f), Offset(cx - unit * 0.22f, floorY - unit * 0.10f), phase)
            val shoulder = Offset(hip.x + unit * 0.04f, hip.y - unit * 0.58f)

            limb(backFoot, backKnee, dimLimb)
            limb(backKnee, hip, dimLimb)
            limb(frontFoot, frontKnee, accent)
            limb(frontKnee, hip, accent)
            limb(hip, shoulder, bodyColor, bodyStroke)
            drawHead(Offset(shoulder.x + 4f, shoulder.y - headRadius * 1.35f))
            joint(frontKnee, true)
            joint(hip, true)
        }

        ExerciseAnimType.OVERHEAD_PRESS -> {
            val footL = Offset(cx - unit * 0.16f, floorY)
            val footR = Offset(cx + unit * 0.16f, floorY)
            val hip = Offset(cx, floorY - unit * 0.88f)
            val shoulder = Offset(cx, floorY - unit * 1.44f)
            val handY = lerp(shoulder.y - unit * 0.56f, shoulder.y - unit * 0.08f, phase)
            val handL = Offset(cx - unit * 0.32f, handY)
            val handR = Offset(cx + unit * 0.32f, handY)
            val elbowL = Offset(cx - unit * 0.42f, lerp(shoulder.y - unit * 0.26f, shoulder.y + unit * 0.16f, phase))
            val elbowR = Offset(cx + unit * 0.42f, elbowL.y)

            limb(footL, hip, bodyColor)
            limb(footR, hip, bodyColor)
            limb(hip, shoulder, bodyColor, bodyStroke)
            limb(Offset(cx - unit * 0.16f, shoulder.y), elbowL, accent)
            limb(elbowL, handL, accent)
            limb(Offset(cx + unit * 0.16f, shoulder.y), elbowR, accent)
            limb(elbowR, handR, accent)
            drawHead(Offset(cx, shoulder.y - headRadius * 1.35f))
            drawDumbbell(handL)
            drawDumbbell(handR)
            joint(Offset(cx - unit * 0.16f, shoulder.y), true)
            joint(Offset(cx + unit * 0.16f, shoulder.y), true)
        }

        ExerciseAnimType.LATERAL_RAISE -> {
            val hip = Offset(cx, floorY - unit * 0.88f)
            val shoulder = Offset(cx, floorY - unit * 1.44f)
            val angle = lerp(0.18f, 1.48f, phase)
            val armLen = unit * 0.62f
            val handL = Offset(cx - unit * 0.14f - sin(angle) * armLen, shoulder.y + cos(angle) * armLen)
            val handR = Offset(cx + unit * 0.14f + sin(angle) * armLen, shoulder.y + cos(angle) * armLen)

            limb(Offset(cx - unit * 0.16f, floorY), hip, bodyColor)
            limb(Offset(cx + unit * 0.16f, floorY), hip, bodyColor)
            limb(hip, shoulder, bodyColor, bodyStroke)
            limb(Offset(cx - unit * 0.16f, shoulder.y), handL, accent)
            limb(Offset(cx + unit * 0.16f, shoulder.y), handR, accent)
            drawHead(Offset(cx, shoulder.y - headRadius * 1.35f))
            drawDumbbell(handL)
            drawDumbbell(handR)
            joint(Offset(cx - unit * 0.16f, shoulder.y), true)
            joint(Offset(cx + unit * 0.16f, shoulder.y), true)
        }

        ExerciseAnimType.BICEP_CURL -> {
            val hip = Offset(cx, floorY - unit * 0.88f)
            val shoulder = Offset(cx, floorY - unit * 1.44f)
            val elbow = Offset(cx + unit * 0.08f, shoulder.y + unit * 0.38f)
            val curlAngle = lerp(-0.20f, 1.75f, phase)
            val forearmLen = unit * 0.36f
            val hand = Offset(elbow.x + cos(curlAngle) * forearmLen * 0.85f + 12f, elbow.y - sin(curlAngle) * forearmLen)

            limb(Offset(cx - unit * 0.06f, floorY), hip, bodyColor)
            limb(hip, shoulder, bodyColor, bodyStroke)
            limb(shoulder, elbow, bodyColor)
            limb(elbow, hand, accent)
            drawHead(Offset(cx + 4f, shoulder.y - headRadius * 1.35f))
            drawDumbbell(hand)
            joint(elbow, true)
        }

        ExerciseAnimType.TRICEP_DIP -> {
            val boxW = unit * 0.44f
            val boxY = floorY - unit * 0.48f
            drawRect(equipColor, Offset(cx - unit * 0.72f, boxY), Size(boxW, unit * 0.48f))
            val drop = phase * unit * 0.34f
            val hand = Offset(cx - unit * 0.36f, boxY)
            val shoulder = Offset(cx - unit * 0.18f, boxY - unit * 0.46f + drop)
            val elbow = Offset(cx - unit * 0.42f, boxY - unit * 0.22f + drop * 0.6f)
            val hip = Offset(cx - unit * 0.02f, boxY - unit * 0.06f + drop)
            val knee = Offset(cx + unit * 0.38f, boxY + unit * 0.04f + drop * 0.4f)
            val foot = Offset(cx + unit * 0.64f, floorY)

            limb(foot, knee, dimLimb)
            limb(knee, hip, dimLimb)
            limb(hip, shoulder, bodyColor, bodyStroke)
            limb(shoulder, elbow, accent)
            limb(elbow, hand, accent)
            drawHead(Offset(shoulder.x + unit * 0.04f, shoulder.y - headRadius * 1.35f))
            joint(elbow, true)
        }

        ExerciseAnimType.PLANK -> {
            val breathe = sin(cycle * 2f * PI.toFloat()) * 4f
            val foot = Offset(cx - unit * 0.86f, floorY - 6f)
            val elbow = Offset(cx + unit * 0.56f, floorY - 6f)
            val hand = Offset(cx + unit * 0.78f, floorY - 6f)
            val hip = Offset(cx - unit * 0.16f, floorY - unit * 0.44f + breathe)
            val shoulder = Offset(cx + unit * 0.52f, floorY - unit * 0.52f + breathe)

            limb(foot, hip, bodyColor)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, elbow, accent)
            limb(elbow, hand, bodyColor)
            drawHead(Offset(shoulder.x + unit * 0.22f, shoulder.y - unit * 0.06f))
            joint(hip, true)
            joint(shoulder, true)
        }

        ExerciseAnimType.HANGING_KNEE_RAISE -> {
            val barY = h * 0.12f
            drawLine(equipColor, Offset(w * 0.28f, barY), Offset(w * 0.72f, barY), strokeWidth = 7f, cap = StrokeCap.Round)
            val hand = Offset(cx, barY + 4f)
            val shoulder = Offset(cx, barY + unit * 0.52f)
            val hip = Offset(cx, shoulder.y + unit * 0.58f)
            val knee = lerpPt(Offset(cx + unit * 0.04f, hip.y + unit * 0.42f), Offset(cx + unit * 0.44f, hip.y - unit * 0.18f), phase)
            val foot = lerpPt(Offset(cx - unit * 0.04f, knee.y + unit * 0.36f), Offset(cx + unit * 0.34f, knee.y + unit * 0.24f), phase)

            limb(hand, shoulder, bodyColor)
            limb(shoulder, hip, accent, bodyStroke)
            limb(hip, knee, accent)
            limb(knee, foot, bodyColor)
            drawHead(Offset(cx + 8f, shoulder.y - headRadius * 0.6f))
            joint(hip, true)
        }

        ExerciseAnimType.GLUTE_BRIDGE -> {
            val foot = Offset(cx + unit * 0.56f, floorY - 4f)
            val knee = Offset(cx + unit * 0.36f, floorY - unit * 0.56f)
            val shoulder = Offset(cx - unit * 0.58f, floorY - 8f)
            val hip = lerpPt(Offset(cx - unit * 0.04f, floorY - 10f), Offset(cx - unit * 0.02f, floorY - unit * 0.54f), phase)

            limb(foot, knee, bodyColor)
            limb(knee, hip, accent)
            limb(hip, shoulder, accent, bodyStroke)
            drawHead(Offset(shoulder.x - unit * 0.22f, floorY - headRadius * 0.9f))
            joint(hip, true)
        }

        ExerciseAnimType.MOUNTAIN_CLIMBER -> {
            val hand = Offset(cx + unit * 0.56f, floorY - 4f)
            val shoulder = Offset(cx + unit * 0.52f, floorY - unit * 0.62f)
            val hip = Offset(cx - unit * 0.18f, floorY - unit * 0.50f)
            val kneeA = lerpPt(Offset(cx - unit * 0.42f, floorY - unit * 0.26f), Offset(cx + unit * 0.18f, floorY - unit * 0.28f), phase)
            val footA = lerpPt(Offset(cx - unit * 0.82f, floorY - 4f), Offset(cx + unit * 0.06f, floorY - unit * 0.08f), phase)
            val kneeB = lerpPt(Offset(cx + unit * 0.18f, floorY - unit * 0.28f), Offset(cx - unit * 0.42f, floorY - unit * 0.26f), phase)
            val footB = lerpPt(Offset(cx + unit * 0.06f, floorY - unit * 0.08f), Offset(cx - unit * 0.82f, floorY - 4f), phase)

            limb(hip, kneeB, dimLimb)
            limb(kneeB, footB, dimLimb)
            limb(hip, shoulder, bodyColor, bodyStroke)
            limb(shoulder, hand, bodyColor)
            limb(hip, kneeA, accent)
            limb(kneeA, footA, accent)
            drawHead(Offset(shoulder.x + unit * 0.20f, shoulder.y - unit * 0.06f))
            joint(kneeA, true)
        }

        ExerciseAnimType.BURPEE -> {
            // Smooth 2-stage transition from standing jump to floor plank
            val hip = lerpPt(Offset(cx, floorY - unit * 1.15f), Offset(cx - unit * 0.18f, floorY - unit * 0.34f), phase)
            val shoulder = lerpPt(Offset(cx, floorY - unit * 1.66f), Offset(cx + unit * 0.48f, floorY - unit * 0.42f), phase)
            val foot = lerpPt(Offset(cx, floorY - unit * 0.28f), Offset(cx - unit * 0.82f, floorY - 4f), phase)
            val hand = lerpPt(Offset(cx, shoulder.y - unit * 0.56f), Offset(cx + unit * 0.54f, floorY - 4f), phase)

            limb(foot, hip, accent)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, hand, bodyColor)
            drawHead(Offset(shoulder.x + lerp(0f, unit * 0.20f, phase), shoulder.y - lerp(headRadius * 1.3f, 6f, phase)))
            joint(hip, true)
        }

        ExerciseAnimType.HIP_FLEXOR_STRETCH -> {
            val glide = phase * unit * 0.14f
            val backKnee = Offset(cx - unit * 0.32f, floorY - 6f)
            val backFoot = Offset(cx - unit * 0.72f, floorY - 6f)
            val frontFoot = Offset(cx + unit * 0.52f, floorY - 4f)
            val hip = Offset(cx - unit * 0.10f + glide, floorY - unit * 0.56f)
            val frontKnee = Offset(cx + unit * 0.44f + glide * 0.4f, floorY - unit * 0.52f)
            val shoulder = Offset(hip.x + unit * 0.04f, hip.y - unit * 0.56f)

            limb(backFoot, backKnee, dimLimb)
            limb(backKnee, hip, accent)
            limb(frontFoot, frontKnee, bodyColor)
            limb(frontKnee, hip, bodyColor)
            limb(hip, shoulder, bodyColor, bodyStroke)
            drawHead(Offset(shoulder.x + 2f, shoulder.y - headRadius * 1.35f))
            joint(hip, true)
        }

        ExerciseAnimType.CAT_COW -> {
            val knee = Offset(cx - unit * 0.40f, floorY - 6f)
            val hand = Offset(cx + unit * 0.44f, floorY - 6f)
            val hip = Offset(cx - unit * 0.38f, floorY - unit * 0.56f)
            val shoulder = Offset(cx + unit * 0.42f, floorY - unit * 0.58f)
            val midSpine = Offset(cx + unit * 0.02f, floorY - unit * 0.56f + lerp(unit * 0.22f, -unit * 0.28f, phase))

            val spinePath = Path().apply {
                moveTo(hip.x, hip.y)
                quadraticTo(midSpine.x, midSpine.y, shoulder.x, shoulder.y)
            }
            limb(knee, hip, bodyColor)
            limb(hand, shoulder, bodyColor)
            drawPath(spinePath, accent, style = Stroke(width = bodyStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawHead(Offset(shoulder.x + unit * 0.20f, shoulder.y + lerp(-unit * 0.12f, unit * 0.14f, phase)))
            joint(midSpine, true)
        }

        ExerciseAnimType.FARMERS_CARRY -> {
            val swing = sin(cycle * 2f * PI.toFloat()) * unit * 0.26f
            val hip = Offset(cx, floorY - unit * 0.88f)
            val shoulder = Offset(cx, floorY - unit * 1.44f)
            val footA = Offset(cx + swing, floorY)
            val footB = Offset(cx - swing, floorY)
            val hand = Offset(cx + unit * 0.06f, floorY - unit * 0.72f)

            limb(footB, hip, dimLimb)
            limb(footA, hip, bodyColor)
            limb(hip, shoulder, accent, bodyStroke)
            limb(shoulder, hand, bodyColor)
            drawHead(Offset(cx, shoulder.y - headRadius * 1.35f))
            drawDumbbell(hand, unit * 0.12f)
            joint(shoulder, true)
        }
    }
}
