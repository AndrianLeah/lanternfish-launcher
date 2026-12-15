package io.github.andrianleah.lanternfish.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.data.PhotoRepository
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import javax.inject.Inject

/** The settings, as the shell shows them for [Screen.Settings]. */
internal class SettingsEntry @Inject constructor(
    private val navigator: LauncherNavigator,
) : FeatureEntry {
    override fun handles(screen: Screen): Boolean = screen is Screen.Settings

    @Composable
    override fun Content(screen: Screen) {
        if (screen is Screen.Settings) SettingsRoute(screen, hiltViewModel(), hiltViewModel(), navigator)
    }
}

/**
 * The settings on [screen]'s section over the view models; it hosts the storage permission launcher of Screensaver.
 * Back from the sidebar lands on the home's Settings button.
 */
@Composable
internal fun SettingsRoute(
    screen: Screen.Settings,
    vm: SettingsViewModel,
    screensaverVm: ScreensaverSettingsViewModel,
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
    val photoPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        screensaverVm.onPermissionResult()
    }
    SettingsScreen(
        section = screen.section,
        state = SettingsUiState(settings, iconPacks, about, iconPreview, homeCount, update, packUpdate?.toString()),
        homeSignal = homeSignal,
        // Keeps the stored home focus: Back from the settings sets its own.
        onSection = { navigator.navigate(Screen.Settings(it), homeFocus) },
        onUpdate = vm::update,
        onDeviceSettings = vm::openSystemSettings,
        onOpenPack = vm::openIconPack,
        updateActions = updateActions,
        onBack = { navigator.navigate(Screen.Home, HomeFocus.SettingsButton) },
        screensaver = {
            // Collected only while Screensaver shows, so that each visit reads the folder again.
            val photoFolder by screensaverVm.photoFolder.collectAsStateWithLifecycle()
            val startDelay by screensaverVm.startDelay.collectAsStateWithLifecycle()
            val canWriteSystem by screensaverVm.canWriteSystem.collectAsStateWithLifecycle()
            SectionScreensaver(
                state = ScreensaverSectionState(settings, photoFolder, startDelay, canWriteSystem),
                onUpdate = vm::update,
                onRequestPermission = { photoPermission.launch(PhotoRepository.PERMISSION) },
                onRescan = screensaverVm::rescan,
                onSetDelay = screensaverVm::setStartDelay,
                onStartNow = screensaverVm::startNow,
            )
        },
    )
}
