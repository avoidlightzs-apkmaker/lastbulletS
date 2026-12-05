package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.story.MehmetMood
import com.example.game.story.StoryCatalog
import com.example.ui.theme.AmberBrass
import com.example.ui.theme.AshGray
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CloakCyan
import com.example.ui.theme.CrimsonRage
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RuinBorder
import com.example.ui.theme.RuinSurface

@Composable
fun CutsceneOverlay(
    state: GameScreenState.Cutscene,
    subtitleLanguage: String,
    onAdvance: () -> Unit,
    onSkip: () -> Unit
) {
    BackHandler { onSkip() }

    val chapter = StoryCatalog.chapter(state.chapterNumber)
    val beat = state.beats[state.beatIndex]
    val moodColor = when (beat.mood) {
        MehmetMood.FURIOUS -> CrimsonRage
        MehmetMood.MANIC -> AmberBrass
        MehmetMood.UNHINGED -> CrimsonRage.copy(alpha = 0.9f)
        MehmetMood.STEALTH -> CloakCyan
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top cinematic letterbox bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.94f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = "CHAPTER ${chapter.number} • ${chapter.title}",
                style = MaterialTheme.typography.labelLarge,
                color = AmberBrass,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("skip_cutscene_button")
            ) {
                Text(
                    text = stringResource(id = R.string.btn_skip_cutscene),
                    style = MaterialTheme.typography.labelLarge,
                    color = AshGray
                )
            }
        }

        // Bottom cinematic dialogue bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            color = Color.Black.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, RuinBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Portrait (Mehmet, Emre Quest Giver, or Tarik)
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, moodColor, RoundedCornerShape(10.dp))
                ) {
                    val res = when {
                        beat.showQuestGiverPortrait -> R.drawable.quest_giver_face
                        beat.showTarikPortrait -> R.drawable.tarik_face
                        else -> R.drawable.mehmet_face
                    }
                    val desc = when {
                        beat.showQuestGiverPortrait -> "Emre Safe Zone quest giver portrait"
                        beat.showTarikPortrait -> "Tarik zombie portrait"
                        else -> "Mehmet portrait"
                    }
                    Image(
                        painter = painterResource(id = res),
                        contentDescription = desc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = beat.speaker,
                            style = MaterialTheme.typography.labelLarge,
                            color = moodColor
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = moodColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = beat.mood.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = moodColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = beat.text(subtitleLanguage),
                        style = MaterialTheme.typography.bodyLarge,
                        color = BoneWhite
                    )
                }

                Button(
                    onClick = onAdvance,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cutscene_next_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberBrass,
                        contentColor = ObsidianBg
                    )
                ) {
                    val isLast = state.beatIndex == state.beats.lastIndex
                    Text(
                        text = if (isLast) (if (state.isOutro) "FINISH" else "ENGAGE") else "NEXT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
