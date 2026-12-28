package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableLongStateOf
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.data.PhotoRepository
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import javax.inject.Inject

/** A permission answer sooner than this came without a question: nobody presses a button that fast. */
private const val NO_DIALOG_MS = 400L

/** The settings, as the shell shows them for [Screen.Settings]. */
internal class SettingsEntry @Inject constructor(
    private val navigator: LauncherNavigator,
) : FeatureEntry {
    override fun handles(screen: Screen): Boolean = screen is Screen.Settings

    @Composable
    override fun Content(screen: Screen) {
        if (screen is Screen.Settings) SettingsRoute(screen, hiltViewModel(), hiltViewModel(), hiltViewModel(), navigator)
    }
}

/**
 * The settings on [screen]'s section over the view models; it hosts the photo permission launcher of Background and
 * Screensaver.
 * Back from the sidebar lands on the home's Settings button.
 */
@Composable
internal fun SettingsRoute(
    screen: Screen.Settings,
    vm: SettingsViewModel,
    screensaverVm: ScreensaverSettingsViewModel,
    photosVm: BackgroundPhotosViewModel,
    navigator: LauncherNavigator,
) {
    val homeFocus by navigator.homeFocus.collectAsStateWithLifecycle()
    val homeSignal by navigator.homeSignal.collectAsStateWithLifecycle()
    val homeCount by vm.homeCount.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    // Collected only here: About reads the device, and the packs ask the package manager.
    val iconPacks by vm.iconPacks.collectAsStateWithLifecycle()
    val about by vm.about.collectAsStateWithLifecycle()
    val iconPreview by vm.iconPreview.collectAsStateWithLifecycle()
    val update by vm.updates.state.collectAsStateWithLifecycle()
    val packUpdate by vm.updates.packUpdate.collectAsStateWithLifecycle()
    val updateActions = remember(vm) { UpdateActions(vm.updates::check, vm.updates::install, vm.updates::allowInstalls) }
    val context = LocalContext.current
    val askedAt = remember { mutableLongStateOf(0L) }
    val photoPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        screensaverVm.readPhotosAgain()
        photosVm.readAgain()
        // Refused for good: Android answers by itself, at once and without asking. Only its own settings can change that.
        if (!it && SystemClock.uptimeMillis() - askedAt.longValue < NO_DIALOG_MS) vm.openAppInfo(context.packageName)
    }
    val askForPhotos = {
        askedAt.longValue = SystemClock.uptimeMillis()
        photoPermission.launch(PhotoRepository.PERMISSION)
    }
    val usageAccess by vm.usageAccess.collectAsStateWithLifecycle()
    val lastCrash by vm.lastCrash.collectAsStateWithLifecycle()
    // Android's settings open as a panel over the launcher, which is paused but never stops.
    LifecycleResumeEffect(vm) {
        vm.readUsageAccess()
        photosVm.readAgain()
        screensaverVm.readPhotosAgain()
        onPauseOrDispose {}
    }
    // Collected only while Background shows, so that each visit reads the folders again.
    val photos = if (screen.section == SettingsSection.BACKGROUND) {
        photosVm.state.collectAsStateWithLifecycle().value
    } else {
        BackgroundPhotos()
    }
    val photoActions = remember(photosVm) {
        BackgroundPhotoActions(allow = askForPhotos, thumbnail = photosVm::thumbnail)
    }
    SettingsScreen(
        section = screen.section,
        state = SettingsUiState(settings, iconPacks, about, iconPreview, homeCount, update, packUpdate?.toString(), photos, usageAccess, lastCrash?.crashedAt),
        homeSignal = homeSignal,
        // Keeps the stored home focus: Back from the settings sets its own.
        onSection = { navigator.navigate(Screen.Settings(it), homeFocus) },
        onUpdate = vm::update,
        onDeviceSettings = vm::openSystemSettings,
        onOpenPack = vm::openIconPack,
        updateActions = updateActions,
        onBack = { navigator.navigate(Screen.Home, HomeFocus.SettingsButton) },
        photoActions = photoActions,
        onAllowUsage = vm::openUsageAccess,
        onReport = screen.onReport,
        onReportProblem = { navigator.navigate(Screen.Report, homeFocus) },
        screensaver = {
            // Collected only while Screensaver shows, so that each visit reads the folder again.
            val photoFolder by screensaverVm.photoFolder.collectAsStateWithLifecycle()
            val photoFolders by screensaverVm.folders.collectAsStateWithLifecycle()
            val startDelay by screensaverVm.startDelay.collectAsStateWithLifecycle()
            val canWriteSystem by screensaverVm.canWriteSystem.collectAsStateWithLifecycle()
            // Android's settings open as a panel over the launcher, which is paused but never stops.
            LifecycleResumeEffect(screensaverVm) {
                screensaverVm.readSystemAgain()
                onPauseOrDispose {}
            }
            SectionScreensaver(
                state = ScreensaverSectionState(photoFolder, photoFolders, startDelay, canWriteSystem),
                onRequestPermission = askForPhotos,
                onSetDelay = screensaverVm::setStartDelay,
                onSystemScreensaver = screensaverVm::openSystemScreensaver,
                onStartNow = screensaverVm::startNow,
            )
        },
    )
}
