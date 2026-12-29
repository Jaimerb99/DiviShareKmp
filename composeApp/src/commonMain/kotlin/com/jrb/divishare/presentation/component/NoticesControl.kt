package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.domain.repo.NoticesAnswer
import com.jrb.divishare.platform.rememberNoticePermission
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.notices_blocked
import divishare.composeapp.generated.resources.notices_needs_install
import divishare.composeapp.generated.resources.notices_offer_no
import divishare.composeapp.generated.resources.notices_offer_text
import divishare.composeapp.generated.resources.notices_offer_title
import divishare.composeapp.generated.resources.notices_offer_yes
import divishare.composeapp.generated.resources.notices_ready
import divishare.composeapp.generated.resources.notices_test_sent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Turning notifications on and off in this device, wherever it is offered. */
class NoticesControl(
    val isAvailable: Boolean,
    val canTest: Boolean,
    val isOn: Boolean,
    val isBusy: Boolean,
    val change: (Boolean) -> Unit,
    val test: () -> Unit,
    val dismissOffer: () -> Unit
)

@Composable
fun rememberNoticesControl(onMessage: (UiText, FeedbackType) -> Unit): NoticesControl {
    val notices = koinInject<NoticeRepository>()
    val scope = rememberCoroutineScope()
    val isOn by remember(notices) { notices.observeIsOn() }.collectAsState(false)
    var isBusy by remember { mutableStateOf(false) }

    fun work(block: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        scope.launch { try { block() } finally { isBusy = false } }
    }

    fun tell(result: DiviResult<NoticesAnswer>) = when (result) {
        is DiviResult.Error -> onMessage(result.error.toUiText(), FeedbackType.ERROR)
        is DiviResult.Success -> when (result.data) {
            NoticesAnswer.ON -> onMessage(UiText.Resource(Res.string.notices_ready), FeedbackType.SUCCESS)
            NoticesAnswer.BLOCKED -> onMessage(UiText.Resource(Res.string.notices_blocked), FeedbackType.INFO)
            NoticesAnswer.NEEDS_INSTALL -> onMessage(UiText.Resource(Res.string.notices_needs_install), FeedbackType.INFO)
        }
    }

    val askPermission = rememberNoticePermission { isGranted ->
        work {
            if (isGranted) tell(notices.turnOn()) else {
                notices.setOffered()
                tell(DiviResult.Success(NoticesAnswer.BLOCKED))
            }
        }
    }
    return NoticesControl(
        isAvailable = notices.isAvailable, canTest = notices.canTest, isOn = isOn, isBusy = isBusy,
        change = { on -> if (on) askPermission() else work { notices.turnOff() } },
        dismissOffer = { scope.launch { notices.setOffered() } },
        test = {
            work {
                when (val result = notices.test()) {
                    is DiviResult.Success -> onMessage(UiText.Resource(Res.string.notices_test_sent), FeedbackType.SUCCESS)
                    is DiviResult.Error -> onMessage(result.error.toUiText(), FeedbackType.ERROR)
                }
            }
        }
    )
}

/** Whether [NoticesOffer] has to be shown: only once. Whatever the answer, it does not come back. */
@Composable
fun shouldOfferNotices(): Boolean {
    val notices = koinInject<NoticeRepository>()
    val wasOffered by remember(notices) { notices.observeWasOffered() }.collectAsState(true)
    return notices.isAvailable && !wasOffered
}

/** [control] has to come from a screen that stays: this card goes away before it has finished turning them on. */
@Composable
fun NoticesOffer(control: NoticesControl) {

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(start = DiviShareDimens.SpacingMedium, top = DiviShareDimens.SpacingMedium, end = DiviShareDimens.SpacingMedium)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(stringResource(Res.string.notices_offer_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(Res.string.notices_offer_text), style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(onClick = control.dismissOffer) { Text(stringResource(Res.string.notices_offer_no)) }
                TextButton(onClick = { control.change(true) }, enabled = !control.isBusy) {
                    Text(stringResource(Res.string.notices_offer_yes), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
