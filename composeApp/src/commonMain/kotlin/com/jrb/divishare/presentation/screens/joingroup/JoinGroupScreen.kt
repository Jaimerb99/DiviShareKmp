package com.jrb.divishare.presentation.screens.joingroup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.ClaimableMember
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.platform.PlatformBackHandler
import com.jrb.divishare.presentation.component.CloseKeyboardOnBack
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.IllustrationImage
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.PaymentReviewRow
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.sheetImePadding
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.model.toGroupIcon
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.illustration_friends
import divishare.composeapp.generated.resources.join_btn
import divishare.composeapp.generated.resources.join_claim_hint
import divishare.composeapp.generated.resources.join_claim_new
import divishare.composeapp.generated.resources.join_claim_title
import divishare.composeapp.generated.resources.join_code_label
import divishare.composeapp.generated.resources.join_code_placeholder
import divishare.composeapp.generated.resources.join_continue_btn
import divishare.composeapp.generated.resources.join_group_appbar
import divishare.composeapp.generated.resources.join_members_count
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Joining with an invitation code happens over the screen it was asked from, so nothing is left behind to come back to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGroupSheet(
    viewModel: JoinGroupViewModel = koinViewModel(),
    // Of an invitation link: it is looked up at once
    initialCode: String? = null,
    onDismiss: () -> Unit,
    onJoined: (String) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is JoinGroupUiEffect.NavigateBack -> onDismiss()
                is JoinGroupUiEffect.NavigateToHome -> onJoined(effect.groupId)
                // showFeedback suspends until dismissed, so it must not block the collector
                is JoinGroupUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
            }
        }
    }
    LaunchedEffect(initialCode) {
        if (initialCode != null) {
            viewModel.sendIntent(JoinGroupUiIntent.CodeChanged(initialCode))
            viewModel.sendIntent(JoinGroupUiIntent.ClickCheckCode)
        }
    }
    // The next time the sheet opens it starts from the code again
    DisposableEffect(Unit) { onDispose { viewModel.sendIntent(JoinGroupUiIntent.Reset) } }

    BrowserBackCloses(onDismiss)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        PlatformBackHandler(enabled = state.preview != null) { viewModel.sendIntent(JoinGroupUiIntent.ClickBack) }
        CloseKeyboardOnBack()
        Box {
            JoinGroupContent(state = state, onIntent = viewModel::sendIntent)
            FeedbackSnackbarHost(snackbarHostState)
        }
    }
}

@Composable
fun JoinGroupContent(
    state: JoinGroupUiState,
    onIntent: (JoinGroupUiIntent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sheetImePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DiviShareDimens.ScreenPadding)
            .padding(bottom = DiviShareDimens.SpacingExtraLarge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(Res.string.join_group_appbar),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
        val preview = state.preview
        if (preview == null) {
            CodeStep(state = state, onIntent = onIntent)
        } else {
            PreviewStep(preview = preview, state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun CodeStep(
    state: JoinGroupUiState,
    onIntent: (JoinGroupUiIntent) -> Unit
) {
    IllustrationImage(Res.drawable.illustration_friends)
    Labeled(label = stringResource(Res.string.join_code_label)) {
        NameTextField(
            value = state.code,
            onValueChange = { onIntent(JoinGroupUiIntent.CodeChanged(it)) },
            placeholder = stringResource(Res.string.join_code_placeholder)
        )
    }
    TextButtonBox(
        modifier = Modifier.widthIn(max = DiviShareDimens.FormMaxWidth).fillMaxWidth(),
        text = stringResource(Res.string.join_continue_btn),
        enabled = state.isCodeComplete && !state.isLoading,
        onClick = { onIntent(JoinGroupUiIntent.ClickCheckCode) }
    )
}

@Composable
private fun PreviewStep(
    preview: InvitationPreview,
    state: JoinGroupUiState,
    onIntent: (JoinGroupUiIntent) -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.primary,
        contentColor = scheme.onPrimary
    ) {
        Row(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(55.dp),
                shape = MaterialTheme.shapes.medium,
                color = scheme.background
            ) {
                Icon(
                    painter = painterResource(preview.icon.toGroupIcon()),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.padding(DiviShareDimens.SpacingSmall)
                )
            }
            Column(modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium)) {
                Text(text = preview.groupName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(Res.string.join_members_count, preview.memberCount),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (preview.claimableMembers.isNotEmpty()) {
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
        Text(
            text = stringResource(Res.string.join_claim_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = stringResource(Res.string.join_claim_hint),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = DiviShareDimens.SpacingSmall)
        )
        Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
            preview.claimableMembers.forEach { member ->
                MemberChoice(
                    label = member.name,
                    selected = state.claimMemberId == member.id,
                    onSelect = { onIntent(JoinGroupUiIntent.SelectMember(member.id)) }
                )
            }
            MemberChoice(
                label = stringResource(Res.string.join_claim_new),
                selected = state.claimMemberId == null,
                onSelect = { onIntent(JoinGroupUiIntent.SelectMember(null)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
    PaymentReviewRow(state.reviewsPayments) { onIntent(JoinGroupUiIntent.SetReviewsPayments(it)) }
    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
    TextButtonBox(
        modifier = Modifier.widthIn(max = DiviShareDimens.FormMaxWidth).fillMaxWidth(),
        text = stringResource(Res.string.join_btn),
        enabled = !state.isLoading,
        onClick = { onIntent(JoinGroupUiIntent.ClickJoin) }
    )
}

@Composable
private fun MemberChoice(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = DiviShareDimens.SpacingExtraSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = DiviShareDimens.SpacingMedium))
    }
}


@Preview(name = "Join - preview", showBackground = true)
@Composable
private fun JoinGroupPreviewStepPreview() {
    DiviShareTheme {
        JoinGroupContent(
            state = JoinGroupUiState(
                code = "AB12CD34",
                preview = InvitationPreview(
                    groupId = "g1", groupName = "Weekend Trip", icon = "airplane", memberCount = 4,
                    claimableMembers = listOf(ClaimableMember("m1", "Carlos"), ClaimableMember("m2", "Lucía"))
                ),
                claimMemberId = "m1"
            ),
            onIntent = {}
        )
    }
}
