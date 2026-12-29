package com.jrb.divishare.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.back_desc
import divishare.composeapp.generated.resources.ic_logo
import divishare.composeapp.generated.resources.ic_users
import divishare.composeapp.generated.resources.log_in
import divishare.composeapp.generated.resources.logo_header_desc
import divishare.composeapp.generated.resources.user_profile_desc
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ToolbarPadding = 8.dp
private val ToolbarActionSize = 48.dp
private val ProfileAvatarSize = 32.dp
private const val AVATAR_THUMBNAIL_PX = 96
private val SECOND_TAP = 400.milliseconds

/**
 * The top of the screens with a tab bar. [title] says where one is; without it, the logo. The two sides are as wide, so
 * what goes between them is in the middle.
 */
@Composable
fun ToolBar(
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onProfileClick: () -> Unit,
    profile: Profile? = null,
    ownAvatar: ByteArray? = null,
    title: String? = null,
    // Which one is on show, to know when it changes
    screen: Any? = null
) {
    val profileDescription = stringResource(Res.string.user_profile_desc)
    // The second of two quick taps on the arrow would close the next screen too
    val changedAt = remember(showBackButton, screen) { TimeSource.Monotonic.markNow() }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = DiviShareDimens.SpacingSmall, vertical = ToolbarPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(ToolbarActionSize)) {
            if (showBackButton) {
                IconButton(onClick = { if (changedAt.elapsedNow() > SECOND_TAP) onBackClick() }, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back_desc),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f).padding(horizontal = DiviShareDimens.SpacingSmall), contentAlignment = Alignment.Center) {
            if (title == null) {
                Image(painter = painterResource(Res.drawable.ic_logo), contentDescription = stringResource(Res.string.logo_header_desc), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary))
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
        IconButton(onClick = onProfileClick, modifier = Modifier.size(ToolbarActionSize)) {
            if (profile != null) {
                ProfileAvatar(
                    name = profile.name,
                    colorKey = profile.id,
                    size = ProfileAvatarSize,
                    photo = ownAvatar ?: profile.avatarUrl?.let { thumbnailUrl(it, AVATAR_THUMBNAIL_PX) },
                    modifier = Modifier.semantics { contentDescription = profileDescription }
                )
            } else {
                Icon(
                    painter = painterResource(Res.drawable.ic_users),
                    contentDescription = profileDescription,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun LoginToolbar() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = DiviShareDimens.SpacingExtraSmall),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(Res.drawable.ic_logo),
            contentDescription = stringResource(Res.string.logo_header_desc),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = stringResource(Res.string.log_in),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

// Applies no window insets: the hosting screen container is responsible for them
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackToolbar(
    onBack: () -> Unit,
    title: String = "",
    // For screens whose container does not already keep the content out of the status bar
    respectStatusBar: Boolean = false
) {
    CenterAlignedTopAppBar(
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.back_desc)
                )
            }
        },
        windowInsets = if (respectStatusBar) WindowInsets.statusBars else WindowInsets(0.dp),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.primary,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

/** A round way back that floats over a screen, so the content can scroll up to the status bar behind it. */
@Composable
fun FloatingBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onBack,
        modifier = modifier.size(FloatingBackSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = FLOATING_BACK_ALPHA),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.back_desc)
            )
        }
    }
}

val FloatingBackSize = 44.dp
private const val FLOATING_BACK_ALPHA = 0.9f
