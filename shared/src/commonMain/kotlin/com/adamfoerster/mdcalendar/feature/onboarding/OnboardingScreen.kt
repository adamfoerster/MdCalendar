package com.adamfoerster.mdcalendar.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.adamfoerster.mdcalendar.core.designsystem.components.MdProgress
import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdOnboardingDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdAlert
import com.adamfoerster.mdcalendar.core.designsystem.components.MdAlertKind
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdCodeBox
import com.adamfoerster.mdcalendar.core.designsystem.components.MdOptionCard
import com.adamfoerster.mdcalendar.core.designsystem.components.MdStepBar
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.FormFactor

/** The two-step welcome: step 1 picks where the events live, step 2 optionally imports an `.ics` file. */
@Composable
fun OnboardingScreen(
    state: OnboardingState,
    formFactor: FormFactor,
    onAction: (OnboardingAction) -> Unit,
    onPickFolder: () -> Unit,
    onPickIcs: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(MdTheme.colors.bg)) {
        when (formFactor) {
            FormFactor.PHONE -> PhoneOnboarding(state, onAction, onPickFolder, onPickIcs)
            FormFactor.DESKTOP -> DesktopOnboarding(state, onAction, onPickFolder, onPickIcs)
        }
    }
}

@Composable
private fun PhoneOnboarding(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    onPickFolder: () -> Unit,
    onPickIcs: () -> Unit,
) {
    val c = MdTheme.colors
    val t = strings.onboarding
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdTheme.spacing.s5, bottom = MdTheme.spacing.s4),
            verticalArrangement = Arrangement.spacedBy(MdOnboardingDimens.phoneGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.common.appName.uppercase(), style = MdTheme.type.wordmark, color = c.text)
                Text(stepLabel(state), style = MdTheme.type.caption, color = c.textMuted)
            }
            MdStepBar(state.step, state.totalSteps)
            if (state.step == 1) {
                Column {
                    Text(t.eyebrow.uppercase(), style = MdTheme.type.h6, color = c.accentText)
                    Spacer8()
                    Text(t.title, style = MdTheme.type.h1, color = c.text)
                    Spacer12()
                    Text(t.bodyPhone, style = MdTheme.type.body, color = c.textMuted)
                }
                Step1Options(state, onPickFolder, onAction)
                Column(verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2)) {
                    Text(t.howSaved, style = MdTheme.type.label, color = c.text)
                    MdCodeBox(t.fileTreeExample)
                }
            } else {
                Step2Content(state, onPickIcs, blockButton = true)
            }
        }
        if (state.step == 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .topBorder(MdTheme.borders.hairline, c.border)
                    .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdTheme.spacing.s3, bottom = MdTheme.spacing.s4),
                verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            ) {
                MdButton(
                    finishLabel(state),
                    { onAction(OnboardingAction.Finish) },
                    size = MdButtonSize.Lg,
                    block = true,
                )
                if (state.import !is ImportStatus.Imported) {
                    MdButton(
                        t.back,
                        { onAction(OnboardingAction.Back) },
                        variant = MdButtonVariant.Tertiary,
                        block = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopOnboarding(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    onPickFolder: () -> Unit,
    onPickIcs: () -> Unit,
) {
    val c = MdTheme.colors
    val t = strings.onboarding
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(MdOnboardingDimens.splitLeftWidth)
                .fillMaxHeight()
                .background(c.surfaceInverse)
                .padding(start = MdTheme.spacing.s7, end = MdTheme.spacing.s7, top = MdTheme.spacing.s8, bottom = MdTheme.spacing.s7),
        ) {
            Text(strings.common.appName.uppercase(), style = MdTheme.type.wordmark, color = c.textInverse)
            Box(modifier = Modifier.weight(1f))
            Text(t.suite.uppercase(), style = MdTheme.type.h6, color = c.accentOnInverse)
            Box(modifier = Modifier.height(MdTheme.spacing.s4))
            Text(
                t.tagline,
                style = MdTheme.type.display.copy(
                    fontSize = MdOnboardingDimens.displaySize,
                    lineHeight = MdOnboardingDimens.displayLine,
                ),
                color = c.textInverse,
            )
            Box(
                modifier = Modifier
                    .padding(top = MdTheme.spacing.s6, bottom = MdTheme.spacing.s5)
                    .width(MdOnboardingDimens.ruleWidth)
                    .height(MdTheme.borders.hairline)
                    .background(c.accentOnInverse),
            )
            Text(
                t.intro,
                style = MdTheme.type.bodyLg,
                color = c.textInverseMuted,
                modifier = Modifier.widthIn(max = MdOnboardingDimens.leftTextMaxWidth),
            )
            MdCodeBox(
                t.fileTreeExample,
                inverse = true,
                modifier = Modifier.padding(top = MdTheme.spacing.s6).widthIn(max = MdOnboardingDimens.leftTextMaxWidth),
            )
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(MdTheme.spacing.s7),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.width(MdOnboardingDimens.formWidth).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s5),
            ) {
                Column {
                    Text(stepLabel(state).uppercase(), style = MdTheme.type.h6, color = c.accentText)
                    Box(modifier = Modifier.height(MdTheme.spacing.s3))
                    MdStepBar(state.step, state.totalSteps)
                }
                if (state.step == 1) {
                    Column {
                        Text(t.title, style = DesktopTitle, color = c.text)
                        Spacer12()
                        Text(t.bodyDesktop, style = MdTheme.type.body, color = c.textMuted)
                    }
                    Step1Options(state, onPickFolder, onAction)
                    MdAlert(MdAlertKind.Info, t.emptyFolderOk)
                } else {
                    Step2Content(state, onPickIcs, blockButton = false)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.import !is ImportStatus.Imported) {
                            MdButton(t.back, { onAction(OnboardingAction.Back) }, variant = MdButtonVariant.Tertiary)
                        }
                        MdButton(finishLabel(state), { onAction(OnboardingAction.Finish) }, size = MdButtonSize.Lg)
                    }
                }
            }
        }
    }
}

@Composable
private fun Step1Options(state: OnboardingState, onPickFolder: () -> Unit, onAction: (OnboardingAction) -> Unit) {
    val t = strings.onboarding
    val enabled = !state.counting
    Column(verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2)) {
        if (state.folderError) MdAlert(MdAlertKind.Error, t.folderFailed)
        Text(t.whereLabel, style = MdTheme.type.label, color = MdTheme.colors.text)
        MdOptionCard(MdIcons.Folder, t.optionPickTitle, t.optionPickDesc, onPickFolder, enabled = enabled)
        MdOptionCard(MdIcons.Folder, t.optionAppTitle, t.optionAppDesc, { onAction(OnboardingAction.UseAppFolder) }, enabled = enabled)
        if (state.counting) Text(t.counting, style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
    }
}

/** Title, body, the folder alert, the import button and its result alert (the buttons that move on are in the layout). */
@Composable
private fun Step2Content(state: OnboardingState, onPickIcs: () -> Unit, blockButton: Boolean) {
    val c = MdTheme.colors
    val t = strings.onboarding
    Column {
        Text(t.step2Title, style = if (blockButton) MdTheme.type.h1 else DesktopTitle, color = c.text)
        Spacer12()
        Text(t.step2Body, style = MdTheme.type.body, color = c.textMuted)
    }
    FolderAlert(state)
    state.importProgress?.let { progress ->
        val t2 = strings.progress
        val text = if (progress.phase == LoadPhase.WRITING) t2.savingCount else t2.importingCount
        if (progress.phase != LoadPhase.READING) {
            // The column already has the page padding.
            MdProgress(
                text.fill("done" to progress.done, "total" to progress.total),
                progress.done,
                progress.total,
                horizontalPadding = 0.dp,
            )
        }
    }
    MdButton(
        text = if (state.import is ImportStatus.Importing) t.importing else t.pickIcs,
        onClick = onPickIcs,
        variant = MdButtonVariant.Secondary,
        block = blockButton,
        leadingIcon = MdIcons.Upload,
        enabled = state.import !is ImportStatus.Importing,
    )
    ImportAlert(state.import)
}

@Composable
private fun FolderAlert(state: OnboardingState) {
    val t = strings.onboarding
    when (val folder = state.folder) {
        is OnboardingFolder.Chosen -> {
            val title = t.folderChosen.fill("folder" to folder.label)
            when (val notes = state.notes) {
                is NoteCount.Found -> MdAlert(
                    MdAlertKind.Success,
                    body = when (notes.n) {
                        0 -> t.notesEmpty
                        1 -> t.notesFoundOne
                        else -> t.notesFound.fill("n" to notes.n)
                    },
                    title = title,
                )
                else -> MdAlert(MdAlertKind.Warning, body = t.notesUnreadable, title = title)
            }
        }
        OnboardingFolder.AppFolder -> MdAlert(MdAlertKind.Info, body = t.appFolderBody, title = t.appFolderTitle)
        null -> Unit
    }
}

@Composable
private fun ImportAlert(status: ImportStatus) {
    val t = strings.onboarding
    when (status) {
        is ImportStatus.Imported -> MdAlert(
            MdAlertKind.Success,
            if (status.n == 1) t.importedOne else t.imported.fill("n" to status.n),
        )
        ImportStatus.NothingNew -> MdAlert(MdAlertKind.Info, t.nothingNew)
        ImportStatus.ReadFailed, ImportStatus.Failed -> MdAlert(MdAlertKind.Error, t.importFailed)
        ImportStatus.Idle, ImportStatus.Importing -> Unit
    }
}

@Composable
private fun stepLabel(state: OnboardingState): String =
    strings.onboarding.stepOf.fill("current" to state.step, "total" to state.totalSteps)

@Composable
private fun finishLabel(state: OnboardingState): String =
    if (state.import is ImportStatus.Imported) strings.onboarding.finish else strings.onboarding.skipAndFinish

@Composable
private fun Spacer8() = Box(modifier = Modifier.height(MdTheme.spacing.s2))

@Composable
private fun Spacer12() = Box(modifier = Modifier.height(MdTheme.spacing.s3))

private val DesktopTitle
    @Composable get() = MdTheme.type.h1.copy(
        fontSize = MdOnboardingDimens.titleSize,
        lineHeight = MdOnboardingDimens.titleLine,
    )
