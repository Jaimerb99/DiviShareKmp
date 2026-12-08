package com.jrb.divishare.presentation.component

import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.add_project_button_desc
import divishare.composeapp.generated.resources.back_desc
import divishare.composeapp.generated.resources.ic_logo
import divishare.composeapp.generated.resources.ic_users
import divishare.composeapp.generated.resources.log_in
import divishare.composeapp.generated.resources.logo_header_desc
import divishare.composeapp.generated.resources.user_profile_desc
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ToolbarPadding = 20.dp
private val ProfileAvatarSize = 32.dp
private val AddButtonSize = 36.dp
private const val AVATAR_THUMBNAIL_PX = 96

private fun Modifier.toolbarAction(onClick: () -> Unit): Modifier =
    clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall))
        .clickable(role = Role.Button, onClick = onClick)

@Composable
fun ToolBar(
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onAddNewProject: () -> Unit,
    onProfileClick: () -> Unit,
    profile: Profile? = null,
    ownAvatar: ByteArray? = null
) {
    val profileDescription = stringResource(Res.string.user_profile_desc)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(ToolbarPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (showBackButton) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.back_desc),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(28.dp)
                    .toolbarAction(onBackClick)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(AddButtonSize)
                    .toolbarAction(onAddNewProject)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.add_project_button_desc),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Image(
            painter = painterResource(Res.drawable.ic_logo),
            contentDescription = stringResource(Res.string.logo_header_desc)
        )

        if (profile != null) {
            ProfileAvatar(
                name = profile.name,
                colorKey = profile.id,
                size = ProfileAvatarSize,
                photo = ownAvatar ?: profile.avatarUrl?.let { thumbnailUrl(it, AVATAR_THUMBNAIL_PX) },
                modifier = Modifier
                    .semantics { contentDescription = profileDescription }
                    .toolbarAction(onProfileClick)
            )
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_users),
                contentDescription = profileDescription,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.toolbarAction(onProfileClick)
            )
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
            contentDescription = stringResource(Res.string.logo_header_desc)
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
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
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
