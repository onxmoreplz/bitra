package com.habittracker.bitra.feature.diary.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.feature.diary.DiaryEditorRoute
import com.habittracker.bitra.feature.diary.DiaryFeedRoute
import com.habittracker.bitra.feature.diary.DiaryListRoute
import com.habittracker.bitra.feature.diary.DiaryLockGate
import java.time.LocalDate

const val DIARY_ROUTE = "diary"
internal const val DATE_ARG = "date"
const val DIARY_ENTRY_ROUTE = "diary/{$DATE_ARG}"

/** 권 하나를 가리키는 숫자 ([DiaryHalf.key]). */
internal const val BOOK_ARG = "book"

/** 보관함에서 꺼낸 지난 다이어리. "diary/{date}" 와 겹치지 않는 주소를 쓴다. */
const val DIARY_BOOK_ROUTE = "diary-book/{$BOOK_ARG}"

/** 모아보기. 권을 주면 그 반기의 글만 본다. */
const val DIARY_FEED_ROUTE = "diary-feed?$BOOK_ARG={$BOOK_ARG}"

/** 다이어리를 보던 중에 알림을 눌러도 같은 화면이 겹쳐 쌓이지 않는다. */
fun NavController.navigateToDiary() = navigate(DIARY_ROUTE) { launchSingleTop = true }

fun NavController.navigateToDiaryEntry(date: LocalDate) = navigate("diary/$date")

fun NavController.navigateToDiaryBook(book: DiaryHalf) = navigate("diary-book/${book.key}")

fun NavController.navigateToDiaryFeed(book: DiaryHalf?) =
    navigate(if (book == null) "diary-feed" else "diary-feed?$BOOK_ARG=${book.key}")

fun NavGraphBuilder.diaryScreens(
    dayPart: () -> DayPart?,
    onBack: (from: String) -> Unit,
    onOpenEntry: (from: String, date: LocalDate) -> Unit,
    onOpenFeed: (from: String, book: DiaryHalf?) -> Unit,
) {
    composable(route = DIARY_ROUTE) {
        val back = { onBack(DIARY_ROUTE) }
        DiaryLockGate(onBack = back, dayPart = dayPart()) { light ->
            DiaryListRoute(
                light = light,
                onBack = back,
                onOpenEntry = { onOpenEntry(DIARY_ROUTE, it) },
                onOpenFeed = { onOpenFeed(DIARY_ROUTE, it) },
            )
        }
    }
    composable(
        route = DIARY_BOOK_ROUTE,
        arguments = listOf(navArgument(BOOK_ARG) { type = NavType.IntType }),
    ) {
        val back = { onBack(DIARY_BOOK_ROUTE) }
        DiaryLockGate(onBack = back, dayPart = dayPart()) { light ->
            DiaryListRoute(
                light = light,
                onBack = back,
                onOpenEntry = { onOpenEntry(DIARY_BOOK_ROUTE, it) },
                onOpenFeed = { onOpenFeed(DIARY_BOOK_ROUTE, it) },
            )
        }
    }
    composable(
        route = DIARY_FEED_ROUTE,
        arguments = listOf(
            navArgument(BOOK_ARG) {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        val back = { onBack(DIARY_FEED_ROUTE) }
        DiaryLockGate(onBack = back, dayPart = dayPart()) { light ->
            DiaryFeedRoute(light = light, onBack = back, onOpenEntry = { onOpenEntry(DIARY_FEED_ROUTE, it) })
        }
    }
    composable(
        route = DIARY_ENTRY_ROUTE,
        arguments = listOf(navArgument(DATE_ARG) { type = NavType.StringType }),
    ) {
        val back = { onBack(DIARY_ENTRY_ROUTE) }
        DiaryLockGate(onBack = back, dayPart = dayPart()) { light -> DiaryEditorRoute(light = light, onBack = back) }
    }
}
