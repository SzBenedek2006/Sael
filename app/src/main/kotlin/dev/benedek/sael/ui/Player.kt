@file:OptIn(ExperimentalFoundationApi::class)

package dev.benedek.sael.ui

import android.content.ContentResolver
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import dev.benedek.sael.R
import dev.benedek.sael.data.model.Track
import dev.benedek.sael.ui.reusable.FlatEdgeLinearProgressIndicator
import dev.benedek.sael.ui.reusable.isPortrait
import dev.benedek.sael.ui.theme.SaelTheme
import dev.benedek.sael.utils.formatDuration
import io.morfly.compose.bottomsheet.material3.BottomSheetState
import io.morfly.compose.bottomsheet.material3.rememberBottomSheetState
import kotlinx.coroutines.launch
import kotlin.isNaN
import kotlin.math.pow

@Stable
object MiniPlayerDimensions {
	val height = Dp(70f)
	val cornerRadius = Dp(12f)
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

@Composable
fun PlayerSheet(
	openFraction: () -> Float,
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit
) {

	Box(modifier.fillMaxSize()) {

		val width = 32.dp
		val height = 4.dp

		content()

		// Drag handle
		val topPaddingDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
		Box(
			Modifier
				.matchParentSize()
				.padding(top = lerp(topPaddingDp, 0.dp, openFraction())),
			Alignment.TopCenter
		) {
			Surface(
				modifier = Modifier
					.padding(vertical = 8.dp) // private DragHandleVerticalPadding = 22.dp
				,
				shape = MaterialTheme.shapes.extraLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			) {
				Box(Modifier.size(width = width, height = height))
			}
		}
	}
}

@Composable
fun Player(
	openFraction: () -> Float,
	modifier: Modifier = Modifier,
	track: Track,
	currentPosition: () -> Long,
	seekTo: (positionMs: Long) -> Unit,
	isPlaying: () -> Boolean,
	resume: () -> Unit,
	pause: () -> Unit
) {
	val isPortrait = isPortrait()

	val outerPadding = 24.dp
	val innerPadding = 16.dp

	@Composable
	fun content(
		imageModifier: Modifier,
		controlsModifier: Modifier
	) {
		PlayerImage(
			imageModifier,
			track.artworkUri.toString()
		)
		PlayerDeck(
			openFraction,
			controlsModifier,
			track,
			seekTo,
			isPlaying,
			pause,
			resume,
			{ TitleArtist(Modifier.weight(1f), track) },
			{
				IconButton(
					onClick = {/*TODO()*/ }
				) {
					Icon(Icons.Outlined.MoreVert, null)
				}
				IconButton(
					onClick = {/*TODO()*/ }
				) {
					Icon(Icons.Outlined.Speed, null)
				}
				IconButton(
					onClick = {/*TODO()*/ }
				) {
					Icon(Icons.Outlined.FavoriteBorder, null)
				}
			},
			currentPosition
		)
	}

	Box(modifier.fillMaxSize()) {
		if (isPortrait) {
			Column(
				Modifier
					.fillMaxSize()
					.padding(outerPadding)
					.safeDrawingPadding()
					.alpha((1 - openFraction()).pow(2))
			) {
				content(
					Modifier
						.weight(0.5f)
						.fillMaxWidth()
						.padding(bottom = innerPadding),
					Modifier
						.weight(0.5f)
						.fillMaxWidth()
						.padding(top = innerPadding),
				)
			}
		} else {
			Row(
				Modifier
					.fillMaxSize()
					.padding(outerPadding)
					.safeDrawingPadding()
					.alpha((1 - openFraction()).pow(2))
			) {
				content(
					Modifier
						.weight(1 / 3f)
						.fillMaxHeight()
						.padding(end = innerPadding),
					Modifier
						.weight(2 / 3f)
						.fillMaxHeight()
						.padding(start = innerPadding),
				)
			}
		}
	}

}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MiniPlayer(
	openFraction: () -> Float,
	isPortrait: Boolean,
	track: Track,
	isPlaying: () -> Boolean,
	pause: () -> Unit,
	play: () -> Unit,
	currentPosition: () -> Long, // In Milliseconds
	bottomSheetState: BottomSheetState<SheetValue>
) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()
	Column(
		Modifier
			.fillMaxWidth()
			.alpha(openFraction().pow(50))
			.clickable(openFraction() == 1f) {
				scope.launch {
					bottomSheetState.animateTo(SheetValue.Expanded)
				}
			}
	) {
		Row(
			Modifier.fillMaxWidth(),
			Arrangement.SpaceBetween,
			Alignment.CenterVertically
		) {
			AsyncImage(
				track.artworkUri,
				null,
				Modifier.size(MiniPlayerDimensions.height - ProgressIndicatorDefaults.LinearTrackStopIndicatorSize)
			)
			TitleArtist(
				Modifier
					.weight(1f)
					.padding(start = 12.dp), track
			)
			IconButton(
				{ Toast.makeText(context, "click", Toast.LENGTH_SHORT).show() },
				enabled = openFraction() > 0.1f
			) {
				Icon(Icons.Outlined.FavoriteBorder, null)
			}
			if (isPortrait) {
				IconButton({ if (isPlaying()) pause() else play() }) {
					if (isPlaying())
						Icon(Icons.Outlined.Pause, null)
					else
						Icon(Icons.Outlined.PlayArrow, null)
				}
			} else {
				Row(
					horizontalArrangement = Arrangement.SpaceAround,
					verticalAlignment = Alignment.CenterVertically
				) {
					IconButton({}, enabled = openFraction() > 0.1f) {
						Icon(Icons.Outlined.SkipPrevious, null)
					}
					IconButton({ if (isPlaying()) pause() else play() }) {
						if (isPlaying())
							Icon(Icons.Outlined.Pause, null)
						else
							Icon(Icons.Outlined.PlayArrow, null)
					}
					IconButton({}, enabled = openFraction() > 0.1f) {
						Icon(Icons.Outlined.SkipPrevious, null)
					}
				}
			}
		}

		val displayProgress =
			if (track.duration > 0) (currentPosition().toFloat() / track.duration).coerceIn(
				0f,
				1f
			) else 0f

		FlatEdgeLinearProgressIndicator({ displayProgress }, Modifier.fillMaxWidth())
	}
}

@Composable
fun PlayerImage(modifier: Modifier = Modifier, artworkUri: String) {
	Box(modifier, Alignment.Center) {
		Box(
			Modifier
				.aspectRatio(1f)
				.fillMaxSize()
		) {
			AsyncImage(
				artworkUri,
				"Cover",
				Modifier
					.fillMaxSize()
					.clip(RoundedCornerShape(MiniPlayerDimensions.cornerRadius))
			)
		}
	}
}

@Composable
fun PlayerDeck(
	openFraction: () -> Float,
	modifier: Modifier = Modifier,
	track: Track,
	seekTo: (positionMs: Long) -> Unit,
	isPlaying: () -> Boolean,
	pause: () -> Unit,
	resume: () -> Unit,
	// TODO: Come up with better names
	titleArtist: @Composable RowScope.() -> Unit,
	titleActions: @Composable RowScope.() -> Unit,
	currentPosition: () -> Long,
) {
	Column(
		modifier,
		Arrangement.Bottom,
		Alignment.CenterHorizontally
	) {
		Spacer(Modifier.padding(top = 48.dp))
		Column(
			Modifier
				.fillMaxWidth()
				.weight(1f),
			Arrangement.Center,
			Alignment.CenterHorizontally
		) {
			Row(Modifier.fillMaxWidth()) {
				titleArtist()
				Row(Modifier.Companion, Arrangement.End) {
					titleActions()
				}

			}

			PlayerSeekBar(track.duration, currentPosition, seekTo)

			PlayerControls(
				isPlaying,
				pause,
				resume,
				openFraction
			)
		}


		Row(Modifier.Companion, verticalAlignment = Alignment.CenterVertically) {
			IconButton(
				onClick = {/*TODO()*/ }
			) {
				Icon(Icons.Outlined.Menu, null)
			}
			IconButton(
				onClick = {/*TODO()*/ }
			) {
				Icon(Icons.Outlined.Lyrics, null)
			}
		}
	}
}

@Composable
fun PlayerControls(
	isPlaying: () -> Boolean,
	pause: () -> Unit,
	resume: () -> Unit,
	openFraction: () -> Float,
) {
	Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
		IconButton(
			onClick = {/*TODO()*/ },
			modifier = Modifier
				.padding(6.dp)
				.size(48.dp),
			enabled = openFraction() < 0.8f
		) {
			Icon(Icons.Rounded.SkipPrevious, null, Modifier.fillMaxSize())
		}
		IconButton(
			onClick = {
				if (isPlaying()) pause()
				else resume()
			},
			modifier = Modifier
				.padding(6.dp)
				.size(72.dp)
		) {
			if (isPlaying())
				Icon(Icons.Outlined.Pause, null, Modifier.fillMaxSize())
			else
				Icon(Icons.Outlined.PlayArrow, null, Modifier.fillMaxSize())
		}
		IconButton(
			onClick = {/*TODO()*/ },
			modifier = Modifier
				.padding(6.dp)
				.size(48.dp),
			enabled = openFraction() < 0.8f
		) {
			Icon(Icons.Rounded.SkipNext, null, Modifier.fillMaxSize())
		}
	}

}

@Composable
fun PlayerSeekBar(
	duration: Long,
	currentPosition: () -> Long,
	seekTo: (positionMs: Long) -> Unit
) {
	Column(Modifier.fillMaxWidth()) {
		val state = rememberSliderState()
		var dragProgress by remember { mutableFloatStateOf(Float.NaN) }

		state.value = if (!dragProgress.isNaN()) {
			dragProgress
		} else {
			if (duration > 0) (currentPosition().toFloat() / duration).coerceIn(
				0f,
				1f
			) else 0f
		}

		// Determine what text to show based on the drag state
		val displayTimeMs = if (!dragProgress.isNaN()) {
			{ (dragProgress * duration).toLong() }
		} else {
			currentPosition
		}


		Slider(
			state = state,
			onValueChange = { newValue ->
				dragProgress = newValue
			},
			onValueChangeFinished = {
				val seekTarget = (dragProgress * duration).toLong()
				seekTo(seekTarget)
				dragProgress = Float.NaN
			},
			track = { sliderState ->
				SliderDefaults.Track(
					sliderState,
					drawStopIndicator = null
				)
			}
		)
		Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
			Text(formatDuration(displayTimeMs()))
			Text(formatDuration(duration))
		}
	}
}


@Composable
fun TitleArtist(modifier: Modifier = Modifier, track: Track) {
	Column(
		verticalArrangement = Arrangement.Center,
		modifier = modifier
	) {
		var typography = MaterialTheme.typography.bodyLarge
		Text(
			text = track.title ?: "",
			style = typography,
			fontWeight = FontWeight.Bold,

			)
		typography = MaterialTheme.typography.bodySmall
		Text(
			text = track.artist ?: "",
			style = typography,
			fontWeight = typography.fontWeight,
			color = LocalContentColor.current.copy(0.7f)
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, showSystemUi = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun MiniPlayerPreview() {
	SaelTheme {
		Surface {
			MiniPlayer(
				openFraction = { 1f },
				isPortrait = true,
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
					artworkUri = "".toUri(),
					lrcPath = null
				),
				isPlaying = { true },
				pause = {},
				play = {},
				currentPosition = { 5L },
				rememberBottomSheetState(
					initialValue = SheetValue.PartiallyExpanded,
					defineValues = {
						// Bottom sheet offset is 60%, meaning it takes 40% of the screen.
						SheetValue.PartiallyExpanded at height(navigationBarHeight + MiniPlayerDimensions.height)
					}
				)
			)
		}
	}
}


@Preview(showBackground = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Preview(showBackground = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES, widthDp = 620, heightDp = 380)
@Composable
private fun PlayerPreview() {
	val context = LocalContext.current
	SaelTheme {
		Surface {
			Player(
				openFraction = { 0.0f },
				modifier = Modifier.Companion,
				track = Track(
					id = 10,
					title = "Title",
					artist = "Artist",
					album = "Album",
					duration = 10,
					trackNumber = 1,
					year = 10,
					path = "",
					mimeType = "",
					bitrate = 10,
					contentUri = "".toUri(),
					artworkUri = "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.drawable.test}".toUri(),
					lrcPath = null
				),
				currentPosition = { 5L },
				seekTo = {},
				isPlaying = { false },
				resume = {},
				pause = {}
			)
		}
	}
}
