@file:OptIn(ExperimentalFoundationApi::class)

package dev.benedek.sael.ui

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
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
import dev.benedek.sael.data.model.Album
import dev.benedek.sael.data.model.Track
import dev.benedek.sael.ui.reusable.TEST_ARTWORK_URI
import dev.benedek.sael.ui.reusable.isPortrait
import dev.benedek.sael.ui.theme.SaelTheme
import dev.benedek.sael.viewmodels.MainViewModel
import io.morfly.compose.bottomsheet.material3.BottomSheetScaffold
import io.morfly.compose.bottomsheet.material3.BottomSheetScaffoldState
import io.morfly.compose.bottomsheet.material3.rememberBottomSheetScaffoldState
import io.morfly.compose.bottomsheet.material3.rememberBottomSheetState
import kotlinx.coroutines.launch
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
	val scope = rememberCoroutineScope()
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
	val albums by viewModel.albums.collectAsState()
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
		val pagerState = rememberPagerState { 2 }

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
				HorizontalPager(
					state = pagerState,
					modifier = Modifier
						.fillMaxSize()
						.padding(paddingValues)
				) { page ->
					var selectedAlbum by remember { mutableStateOf<Album?>(null) }

					when (page) {
						//Tracks
						0 -> {
							LazyColumn(
								modifier = Modifier
									.fillMaxSize(),
								verticalArrangement = Arrangement.Top,
								horizontalAlignment = Alignment.CenterHorizontally
							) {
								items(tracks) { track: Track ->
									MusicItemCard(
										track.artworkUri.toString(),
										track.title ?: "",
										track.artist ?: "",
										{ viewModel.playTrack(track) },
										{/*TODO*/ }
									)
									Log.d("debug", track.toString())
								}
							}
						}
						//Albums
						1 -> {
							if (selectedAlbum == null) {
								LazyColumn(
									modifier = Modifier
										.fillMaxSize(),
									verticalArrangement = Arrangement.Top,
									horizontalAlignment = Alignment.CenterHorizontally
								) {
									items(albums) { album: Album ->
										MusicItemCard(
											album.artworkUri.toString(),
											album.title ?: "",
											album.artist ?: "",
											{ selectedAlbum = album }, // TODO: make album page
											{}
										)
										Log.d("debug", album.toString())
									}
								}
							} else {
								AlbumPage(selectedAlbum!!, viewModel::playTrack) {
									selectedAlbum = null
								}
							}
						}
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
				onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
			)
			NavigationBarItem(
				icon = {
					Icon(
						Icons.Outlined.Album,
						contentDescription = "Music Library"
					)
				},
				selected = true,
				onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
			)
		}
	}
}

@Composable
fun AlbumPage(album: Album, playTrack: (Track) -> Unit, onBack: () -> Unit) {
	// Tracklist
	LazyColumn(
		modifier = Modifier
			.fillMaxSize(),
		verticalArrangement = Arrangement.Top,
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		item {
			// Header
			Box(
				Modifier,
				Alignment.BottomCenter
			) {

				AsyncImage(
					album.artworkUri.toString(),
					"Cover",
					Modifier
						.fillMaxSize()
						.blur( // Android 13 and up!
							blurRadiusSpec = BlurRadiusSpec.verticalGradient(
								listOf(
									BlurStop(0f, 0.dp),
									BlurStop(2/3f, 0.dp),
									BlurStop(0.75f, 2.dp),
									BlurStop(0.8f, 5.dp),
									BlurStop(1f, 24.dp),
								)
							)
						)
						.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
						.drawWithContent {
							drawContent()
							drawRect(
								brush = Brush.verticalGradient(
									0f to Color.Black,
									0.5f to Color.Black,
									0.9f to Color.Black.copy(0.1f),
									1f to Color.Transparent,

								),
								blendMode = BlendMode.DstIn
							)
						},
					contentScale = ContentScale.FillWidth
				)
				// Actions and title
				Row(
					Modifier.padding(16.dp),
					horizontalArrangement = Arrangement.Center,
					verticalAlignment = Alignment.CenterVertically
				) {
					IconButton({/*FIXME*/}) {
						val isFavourite = false /*FIXME*/
						if (isFavourite) {
							Icon(Icons.Default.Favorite, null /*FIXME*/)
						} else {
							Icon(Icons.Default.FavoriteBorder, null /*FIXME*/)
						}
					}
					Spacer(Modifier.size(48.dp))
					Column(
						Modifier.weight(1f),
						Arrangement.Center,
						Alignment.CenterHorizontally
					) {
						Text(
							album.title ?: "",
							textAlign = TextAlign.Center,
							style = MaterialTheme.typography.headlineMedium
						)
						Text(
							album.artist ?: "",
							textAlign = TextAlign.Center,
							style = MaterialTheme.typography.bodyMedium
						)
					}
					IconButton({/*FIXME*/}) {
						Icon(Icons.Outlined.Shuffle, null /*FIXME*/)
					}
					FilledTonalIconButton({/*FIXME*/}) {
						Icon(Icons.Outlined.PlayArrow, null /*FIXME*/, Modifier.size(48.dp))
					}
				}
			}
		}
		items(album.tracks) { track: Track ->
			MusicItemCard(
				track.artworkUri.toString(),
				track.title ?: "",
				track.artist ?: "",
				{ playTrack(track) },
				{/*TODO*/ }
			)
			Log.d("debug", track.toString())
		}
	}
}
@Composable
fun MusicItemCard(imageUri: String, title: String, description: String, onClick: () -> Unit, onFavoriteClick: () -> Unit) {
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
				imageUri,
				"Cover",
				Modifier.size(MiniPlayerDimensions.height)
			)

			ColumnCard(
				title,
				description,
				Modifier
					.weight(1f)
					.padding(start = 12.dp)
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
private fun MusicItemCardPreview() {
	SaelTheme(true) {
		Surface {
			MusicItemCard(
				title = "Title",
				description = "Artist",
				imageUri = TEST_ARTWORK_URI,
				onClick = {},
				onFavoriteClick = {}
			)
		}
	}
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AlbumPagePreview() {
	SaelTheme {
		Surface {
			AlbumPage(
				Album(
					id = 1,
					title = "Title",
					artist = "Artist",
					duration = 0,
					year = 0,
					artworkUri = TEST_ARTWORK_URI.toUri(),
					path = "",
					tracks = emptyList(),
				),
				{},
				{}
			)
		}
	}
}
