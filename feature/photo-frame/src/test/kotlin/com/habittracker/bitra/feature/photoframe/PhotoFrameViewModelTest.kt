package com.habittracker.bitra.feature.photoframe

import android.graphics.Bitmap
import com.habittracker.bitra.core.data.repository.FramePhoto
import com.habittracker.bitra.core.model.PhotoCrop
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestFramePhotoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 고른 사진이 안드로이드 Bitmap 이라 Robolectric 위에서 돈다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoFrameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val old = FramePhoto("old")
    private val repository = TestFramePhotoRepository(old)
    private lateinit var viewModel: PhotoFrameViewModel

    @Before
    fun setUp() {
        repository.opens = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        viewModel = PhotoFrameViewModel(repository)
    }

    private val state get() = viewModel.state.value

    private fun send(vararg intents: PhotoFrameIntent) = intents.forEach(viewModel::onIntent)

    @Test
    fun aPickedPhotoWaitsInTheFrameUntilItIsPlaced() = runTest {
        send(PhotoFrameIntent.PickPhoto("new"))
        assertEquals("new", state.picked?.source)
        assertFalse(state.isBusy)
        assertEquals(old, repository.photo.value)
    }

    @Test
    fun placingSavesTheAdjustedCropAndGoesBack() = runTest {
        send(
            PhotoFrameIntent.PickPhoto("new"),
            PhotoFrameIntent.AdjustPhoto(panX = 0.5f, panY = 0f, zoomBy = 2f),
            PhotoFrameIntent.PlacePhoto,
        )
        val crop = checkNotNull(repository.placedCrop)
        assertEquals(2f, crop.zoom, 0.01f)
        assertTrue(crop.centerX < PhotoCrop().centerX)
        assertEquals(FramePhoto("new"), state.photo)
        assertNull(state.picked)
        assertEquals(PhotoFrameSideEffect.PhotoPlaced, viewModel.sideEffect.first())
    }

    @Test
    fun aPhotoThatDoesNotOpenKeepsTheOldOne() = runTest {
        repository.opens = null
        send(PhotoFrameIntent.PickPhoto("broken"))
        assertTrue(state.failed)
        assertNull(state.picked)
        assertEquals(old, state.photo)
    }

    @Test
    fun aFailedSaveLeavesThePhotoToTryAgain() = runTest {
        send(PhotoFrameIntent.PickPhoto("new"))
        repository.opens = null
        send(PhotoFrameIntent.PlacePhoto)
        assertTrue(state.failed)
        assertNotNull(state.picked)
        assertFalse(state.isBusy)
    }

    @Test
    fun cancellingKeepsTheOldPhoto() = runTest {
        send(PhotoFrameIntent.PickPhoto("new"), PhotoFrameIntent.CancelPick)
        assertNull(state.picked)
        assertEquals(old, state.photo)
    }

    @Test
    fun removingEmptiesTheFrame() = runTest {
        send(PhotoFrameIntent.RemovePhoto)
        assertNull(state.photo)
    }
}
