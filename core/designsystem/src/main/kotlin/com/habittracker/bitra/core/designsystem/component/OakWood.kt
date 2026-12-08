package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.habittracker.bitra.core.designsystem.R

/** 오크 나무결 사진. 한 해 보기의 달력 판과 메인 책장이 같은 나무를 쓴다. 놓인 크기에 맞춰 잘라 채운다. */
@Composable
fun OakWood(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.oak_wood),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}
