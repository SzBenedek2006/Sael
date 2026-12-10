@file:OptIn(ExperimentalFoundationApi::class)

package dev.benedek.sael.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.AndroidUiModes.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import dev.benedek.sael.data.model.Track
import dev.benedek.sael.ui.reusable.TEST_ARTWORK_URI
import dev.benedek.sael.ui.reusable.isPortrait
import dev.benedek.sael.ui.theme.SaelTheme
import dev.benedek.sael.viewmodels.MainViewModel
import io.morfly.compose.bottomsheet.material3.BottomSheetScaffold
import io.morfly.compose.bottomsheet.material3.BottomSheetScaffoldState
import io.morfly.compose.bottomsheet.material3.rememberBottomSheetScaffoldState
import io.morfly.compose.bottomsheet.material3.rememberBottomSheetState
import kotlin.math.pow


// I still don't understand why Compose doesn't have accessible properties like expanded ratio.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun bottomSheetExpandedRatio(
	scaffoldState: BottomSheetScaffoldState<SheetValue>,
	navbarHeight: Dp
): () -> Float {
	val density = LocalDensity.current
	val windowInfo = LocalWindowInfo.current
	val navbarHeightPx = with(density) { navbarHeight.toPx() }
	val playerHeightPx = with(density) { MiniPlayerDimensions.height.toPx() }
	val miniStateHeight = windowInfo.containerSize.height - navbarHeightPx - playerHeightPx


	return {
		try {
			val currentOffset = scaffoldState.sheetState.requireOffset()
			(currentOffset / miniStateHeight).coerceIn(0f, 1f)
		} catch (e: IllegalStateException) {
			1f
		}
	}
}

@Composable
fun getCurrentSheetCornerRadius(progress: () -> Float): Dp {
	return lerp(0.dp, MiniPlayerDimensions.cornerRadius, progress().pow(1 / 4f))
}


@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun Main() {
	val viewModel: MainViewModel = viewModel()
	val bottomWindowInset = with(LocalDensity.current) {
		WindowInsetsCompat.toWindowInsetsCompat(LocalView.current.rootWindowInsets!!)
			.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom.toDp()
	}

	var isDismissable by remember { mutableStateOf(true) }
	val density = LocalDensity.current


	val bottomSheetState = rememberBottomSheetState(
		initialValue = SheetValue.Hidden,
		defineValues = {
			// Bottom sheet height is 100 dp.
			if (isDismissable) SheetValue.Hidden at height(0)
			// Bottom sheet offset is 60%, meaning it takes 40% of the screen.
			SheetValue.PartiallyExpanded at height(navigationBarHeight + bottomWindowInset + MiniPlayerDimensions.height)
			// Bottom sheet height is equal to its content height.
			SheetValue.Expanded at height(100)
		},
		// The default { 0f } values are trash, IDK why they did that.
		positionalThreshold = { distance -> distance * 0.5f },
		velocityThreshold = { with(density) { 150.dp.toPx() } },
	)



	LaunchedEffect(navigationBarHeight, bottomWindowInset, bottomSheetState.currentValue) {
		isDismissable = bottomSheetState.currentValue != SheetValue.Expanded
		bottomSheetState.refreshValues()
		if (bottomSheetState.currentValue == SheetValue.Hidden) viewModel.stop()
	}

	val scaffoldState = rememberBottomSheetScaffoldState(
		sheetState = bottomSheetState
	)
	val progress = bottomSheetExpandedRatio(scaffoldState, navigationBarHeight + bottomWindowInset)
	val sheetCornerRadius = getCurrentSheetCornerRadius(progress)
	val context = LocalContext.current

	val tracks by viewModel.tracks.collectAsState()
	LaunchedEffect(Unit) {
		viewModel.scanTracks(context)
	}

	// If the currently playing track is dismissed from somewhere else.
	LaunchedEffect(viewModel.track) {
		if (viewModel.track == null) scaffoldState.sheetState.animateTo(SheetValue.Hidden)
		else {
			if (scaffoldState.sheetState.currentValue == SheetValue.Hidden) {
				scaffoldState.sheetState.animateTo(SheetValue.PartiallyExpanded)
			}
		}
	}


	Box(
		modifier = Modifier.fillMaxSize()
	) {
		BottomSheetScaffold(
			scaffoldState = scaffoldState,
			// sheetPeekHeight = navBarHeightDp + MiniPlayerDimensions.height,
			topBar = {
				TopAppBar(
					title = { Text("Sael") }
				)
			},
			sheetContent = {
				PlayerSheet(
					progress,
				) {
					viewModel.track?.let {
						MiniPlayer(
							progress,
							isPortrait(),
							it, // track if not null
							viewModel::isPlaying,
							viewModel::pause,
							viewModel::resume,
							viewModel::currentPositionMs,
							bottomSheetState
						)
						Player(
							progress,
							Modifier,
							it,
							{ viewModel.currentPositionMs },
							viewModel::seekTo,
							viewModel::isPlaying,
							viewModel::resume,
							viewModel::pause
						)
					}
				}
			},
			sheetShape = RoundedCornerShape(
				topStart = sheetCornerRadius,
				topEnd = sheetCornerRadius
			),
			sheetDragHandle = {
				// Already drawn inside Content(), don't draw here
			},
			sheetMaxWidth = Float.POSITIVE_INFINITY.dp
		) { paddingValues ->
			Surface {
				LazyColumn(
					modifier = Modifier
						.fillMaxSize()
						.padding(paddingValues),
					verticalArrangement = Arrangement.Top,
					horizontalAlignment = Alignment.CenterHorizontally
				) {
					items(tracks) { track: Track ->
						TrackListItem(track, { viewModel.playTrack(track) }, {/*TODO*/ })
					}
				}
			}
		}

		NavigationBar(
			modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    translationY = lerp(size.height, 0f, progress())
                }
		) {
			NavigationBarItem(
				icon = {
					Icon(
						Icons.Outlined.LibraryMusic,
						contentDescription = "Music Library"
					)
				},
				selected = true,
				onClick = {/*TODO*/}
			)
			NavigationBarItem(
				icon = {
					Icon(
						Icons.Outlined.Album,
						contentDescription = "Music Library"
					)
				},
				selected = true,
				onClick = {/*TODO*/}
			)
		}
	}
}

@Composable
fun TrackListItem(track: Track, onClick: () -> Unit, onFavoriteClick: () -> Unit) {
	Column(
		Modifier
			.fillMaxWidth()
			.clickable(onClick = onClick)
	) {
		Row(
			Modifier.fillMaxWidth(),
			Arrangement.SpaceBetween,
			Alignment.CenterVertically
		) {

			AsyncImage(
				track.artworkUri,
				"Cover",
				Modifier.size(MiniPlayerDimensions.height)
			)

			TitleArtist(
				Modifier
					.weight(1f)
					.padding(start = 12.dp), track
			)
			IconButton(
				onFavoriteClick
			) {
				Icon(Icons.Outlined.FavoriteBorder, null)
			}

		}
		// FlatEdgeLinearProgressIndicator({0.5f}, Modifier.fillMaxWidth())
	}
}


@Preview(showBackground = true, showSystemUi = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun MainPreview() {
	SaelTheme {
		Main()
	}
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun TrackListItemPreview() {
	SaelTheme(true) {
		Surface {
			TrackListItem(
				track = Track(
					id = 10,
					title = "Title",
					artist = "Artist",
					album = "Album",
					duration = 10L,
					trackNumber = 1,
					year = 10,
					path = "",
					mimeType = "",
					bitrate = 10,
					contentUri = "".toUri(),
					artworkUri = TEST_ARTWORK_URI.toUri(),
					lrcPath = null
				),
				onClick = {},
				onFavoriteClick = {}
			)
		}
	}
}
