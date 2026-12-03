package com.readyplayerai.gainsgoblin.ui.compose.journal

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.readyplayerai.gainsgoblin.R
import com.readyplayerai.gainsgoblin.model.WorkoutExercise
import com.readyplayerai.gainsgoblin.model.WorkoutSet
import com.readyplayerai.gainsgoblin.ui.compose.CategoryMarker
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal data class JournalPrCelebration(
    val exerciseName: String?,
    val isRepPr: Boolean,
    @param:StringRes val labelRes: Int,
)

internal fun findJournalPr(exercises: List<WorkoutExercise>): JournalPrCelebration? {
    exercises.firstOrNull { it.MaxRepsPR }?.let {
        return JournalPrCelebration(it.Exercise, isRepPr = true, labelRes = R.string.journal_pr_rep)
    }
    exercises.firstOrNull { it.MaxWeightPR }?.let {
        return JournalPrCelebration(it.Exercise, isRepPr = false, labelRes = R.string.journal_pr_weight)
    }
    return null
}

@Composable
internal fun JournalExerciseCard(
    exercise: WorkoutExercise,
    category: String?,
    onCardStats: () -> Unit,
    onQuickAdd: () -> Unit,
    onOpenCustom: () -> Unit,
    onSetActions: (Int) -> Unit,
    onExerciseNote: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sets = exercise.Sets.orEmpty()
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val categoryLabel = category?.takeIf { it.isNotBlank() } ?: "—"
    val volumeText = NumberFormat.getIntegerInstance(Locale.getDefault())
        .format((exercise.Volume ?: 0.0).roundToInt())

    val prLabelRes = when {
        exercise.MaxRepsPR -> R.string.journal_pr_rep
        exercise.MaxWeightPR -> R.string.journal_pr_weight
        else -> null
    }
    val prIsRep = exercise.MaxRepsPR
    val prSetIndex = if (prLabelRes != null) {
        sets.indexOfFirst { set ->
            if (prIsRep) set.reps == exercise.MaxReps else set.weight == exercise.MaxWeight
        }
    } else {
        -1
    }

    var noteEditing by remember { mutableStateOf(false) }
    var noteText by remember(exercise.Comment) { mutableStateOf(exercise.Comment.orEmpty()) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var hadFocus by remember { mutableStateOf(false) }

    fun commitNote() {
        if (!noteEditing) return
        hadFocus = false
        val trimmed = noteText.trim()
        onExerciseNote(trimmed.ifBlank { null })
        noteEditing = false
    }

    fun beginNoteEdit() {
        noteText = exercise.Comment.orEmpty()
        noteEditing = true
    }

    LaunchedEffect(noteEditing) {
        if (noteEditing) focusRequester.requestFocus()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryMarker(category = category, size = 18.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.Exercise ?: "",
                        style = TextStyle(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.01).em,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            sets.isEmpty() -> stringResource(
                                R.string.journal_card_meta_no_sets,
                                categoryLabel,
                            )
                            sets.size == 1 -> stringResource(
                                R.string.journal_card_meta_one_set,
                                categoryLabel,
                                volumeText,
                            )
                            else -> stringResource(
                                R.string.journal_card_meta,
                                categoryLabel,
                                sets.size,
                                volumeText,
                            )
                        },
                        fontSize = 13.sp,
                        color = onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onCardStats,
                    modifier = Modifier.size(32.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_leaderboard_24px),
                        contentDescription = stringResource(R.string.journal_open_stats),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(modifier = Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    if (sets.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.journal_no_sets),
                                fontSize = 13.sp,
                                color = onSurfaceVariant,
                            )
                        }
                    } else {
                        sets.forEachIndexed { index, set ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                            }
                            JournalSetRowContent(
                                set = set,
                                index = index,
                                isPr = index == prSetIndex,
                                prLabelRes = prLabelRes,
                                hideComment = !exercise.Comment.isNullOrBlank() &&
                                    set.comment == exercise.Comment,
                                onSetActions = onSetActions,
                            )
                        }
                    }
                }
            }

            if (noteEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(43.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        hadFocus = true
                                    } else if (hadFocus) {
                                        commitNote()
                                    }
                                },
                            textStyle = TextStyle(
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    commitNote()
                                    focusManager.clearFocus()
                                },
                            ),
                            decorationBox = { inner ->
                                Box {
                                    if (noteText.isBlank()) {
                                        Text(
                                            text = stringResource(R.string.journal_exercise_note_empty),
                                            fontSize = 13.5.sp,
                                            color = onSurfaceVariant,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
            } else {
                val exerciseNote = exercise.Comment
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { beginNoteEdit() }
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            if (!exerciseNote.isNullOrBlank()) {
                                R.drawable.ic_format_quote_24px
                            } else {
                                R.drawable.ic_create_24px
                            },
                        ),
                        contentDescription = null,
                        tint = onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    if (!exerciseNote.isNullOrBlank()) {
                        Text(
                            text = exerciseNote,
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.journal_exercise_note_empty),
                            fontSize = 13.5.sp,
                            color = onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onOpenCustom,
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sliders_24px),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Button(
                    onClick = onQuickAdd,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    enabled = sets.isNotEmpty(),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add_24px),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (sets.isNotEmpty()) {
                                val last = sets.last()
                                stringResource(
                                    R.string.journal_quick_add,
                                    formatWeightDisplay(last.weight),
                                    formatRepsDisplay(last.reps),
                                )
                            } else {
                                stringResource(R.string.journal_add_set)
                            },
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight(650),
                        )
                    }
                }

                IconButton(
                    onClick = { beginNoteEdit() },
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_note_24px),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalSetRowContent(
    set: WorkoutSet,
    index: Int,
    isPr: Boolean,
    @StringRes prLabelRes: Int?,
    hideComment: Boolean,
    onSetActions: (Int) -> Unit,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clickable(role = Role.Button) { onSetActions(index) }
                .padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (index + 1).toString(),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatWeightDisplay(set.weight),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 21.sp,
                    fontWeight = FontWeight(650),
                    color = onSurface,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "kg",
                    fontSize = 13.sp,
                    color = onSurfaceVariant,
                )
                Text(
                    text = "×",
                    fontSize = 13.sp,
                    color = onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Text(
                    text = formatRepsDisplay(set.reps),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight(650),
                    color = onSurface,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "reps",
                    fontSize = 12.5.sp,
                    color = onSurfaceVariant,
                )
                if (isPr && prLabelRes != null) {
                    Spacer(Modifier.width(8.dp))
                    PrBadge(labelRes = prLabelRes)
                }
            }
            if (!set.comment.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_note_24px),
                    contentDescription = null,
                    tint = onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(
                onClick = { onSetActions(index) },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24px),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        val comment = if (hideComment) null else set.comment
        if (!comment.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PaddingValues(start = 50.dp, end = 14.dp))
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_note_24px),
                    contentDescription = null,
                    tint = onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = comment,
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PrBadge(@StringRes labelRes: Int) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "prBadge",
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_star_fill0_wght400_grad0_opsz24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(labelRes),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

private fun formatWeightDisplay(value: Double?): String {
    if (value == null) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

private fun formatRepsDisplay(value: Double?): String = value?.roundToInt()?.toString() ?: ""
