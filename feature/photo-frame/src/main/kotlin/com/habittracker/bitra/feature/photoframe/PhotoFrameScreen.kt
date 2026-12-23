package com.habittracker.bitra.feature.photoframe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.WallBackdrop

@Composable
internal fun PhotoFrameRoute(onBack: () -> Unit, viewModel: PhotoFrameViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                PhotoFrameSideEffect.PhotoPlaced -> currentOnBack()
            }
        }
    }
    // 시스템 사진 선택 창: 고른 사진 한 장만 앱에 보이므로 사진 권한을 묻지 않는다
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { viewModel.onIntent(PhotoFrameIntent.PickPhoto(it.toString())) }
    }
    PhotoFrameScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onChoosePhoto = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        onBack = onBack,
    )
}

/** 액자: 메인과 같은 벽에 액자를 크게 걸어 두고, 아래에서 사진을 고르거나 뺀다. 고른 사진은 액자 안에서 바로 맞춘다. */
@Composable
internal fun PhotoFrameScreen(
    state: PhotoFrameState,
    onIntent: (PhotoFrameIntent) -> Unit,
    onChoosePhoto: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        WallBackdrop(modifier = Modifier.matchParentSize(), bright = true)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        ) {
            FrameTopBar(onBack = onBack)
            FrameStage(
                state = state,
                onAdjust = { panX, panY, zoomBy -> onIntent(PhotoFrameIntent.AdjustPhoto(panX, panY, zoomBy)) },
                modifier = Modifier.weight(1f),
            )
            FrameCaption(state = state)
            FrameButtons(state = state, onIntent = onIntent, onChoosePhoto = onChoosePhoto)
        }
    }
}

@Composable
private fun FrameTopBar(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 10.dp)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.photo_frame_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(R.string.photo_frame_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** 지금 할 일 한 줄과, 사진이 어디에 저장되는지. */
@Composable
private fun FrameCaption(state: PhotoFrameState) {
    val hint = when {
        state.failed -> R.string.photo_frame_failed
        state.picked != null -> R.string.photo_frame_adjust
        state.photo == null -> R.string.photo_frame_empty
        else -> null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
        // 글이 나왔다 사라져도 액자가 움직이지 않게 두 줄 자리를 늘 둔다
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 24.dp),
    ) {
        if (hint != null) {
            Text(text = stringResource(hint), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        Text(
            text = stringResource(R.string.photo_frame_private),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FrameButtons(state: PhotoFrameState, onIntent: (PhotoFrameIntent) -> Unit, onChoosePhoto: () -> Unit) {
    val adjusting = state.picked != null
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
    ) {
        if (adjusting || state.photo != null) {
            val cancel = if (adjusting) R.string.photo_frame_cancel else R.string.photo_frame_remove
            BitraSecondaryButton(
                text = stringResource(cancel),
                onClick = {
                    onIntent(if (adjusting) PhotoFrameIntent.CancelPick else PhotoFrameIntent.RemovePhoto)
                },
                enabled = !state.isBusy,
                modifier = Modifier.weight(1f),
            )
        }
        val confirm = when {
            adjusting -> R.string.photo_frame_place
            state.photo != null -> R.string.photo_frame_change
            else -> R.string.photo_frame_choose
        }
        BitraButton(
            text = stringResource(confirm),
            onClick = { if (adjusting) onIntent(PhotoFrameIntent.PlacePhoto) else onChoosePhoto() },
            enabled = !state.isBusy,
            loading = state.isBusy,
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier.weight(1f),
        )
    }
}
