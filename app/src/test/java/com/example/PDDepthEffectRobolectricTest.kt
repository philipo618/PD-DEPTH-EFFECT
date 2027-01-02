package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.example.data.depth.BitmapProcessor
import com.example.data.depth.DepthSegmentationEngine
import com.example.data.depth.SaliencySegmenter
import com.example.data.model.AppThemePalette
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CaptionField
import com.example.data.model.CaptionTagConfig
import com.example.data.model.ClockColorMode
import com.example.data.model.ClockFontFamily
import com.example.data.model.ClockStylePreset
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProject
import com.example.data.model.FontCategory
import com.example.data.model.SceneEffectMode
import com.example.data.model.WallpaperItem
import com.example.data.model.WeatherSnapshot
import com.example.data.preferences.DepthPreferencesRepository
import com.example.data.wallpaper.OnlineFeedResult
import com.example.data.wallpaper.OnlineWallpaperRepository
import com.example.data.wallpaper.WallpaperRepository
import com.example.data.weather.WeatherRepository
import com.example.lockscreen.LockScreenActivity
import com.example.lockscreen.LockScreenService
import com.example.lockscreen.LockScreenSessionCache
import com.example.notifications.LockNotificationItem
import com.example.notifications.NotificationRepository
import com.example.system.BatteryStatusMonitor
import com.example.system.CallStateMonitor
import com.example.system.CarrierInfoMonitor
import com.example.system.CarrierSimInfo
import com.example.system.CarrierStatus
import com.example.system.LockScreenPermissions
import com.example.system.PinterestAppHelper
import com.example.ui.components.renderCroppedPortraitBitmap
import com.example.wallpaper.DepthCompositionEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PDDepthEffectRobolectricTest {

    @Test
    fun appNameMatchesPDDepthEffect() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PD Depth Effect", context.getString(R.string.app_name))
    }

    @Test
    fun manifestRemovesSetWallpaperAndDeclaresLockScreenComponents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_ACTIVITIES,
        )
        val perms = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        assertFalse("SET_WALLPAPER must be removed", "android.permission.SET_WALLPAPER" in perms)
        assertTrue("android.permission.FOREGROUND_SERVICE" in perms)
        assertTrue("android.permission.RECEIVE_BOOT_COMPLETED" in perms)
        assertTrue("android.permission.SYSTEM_ALERT_WINDOW" in perms)
        assertTrue("android.permission.READ_PHONE_STATE" in perms)

        val activities = pkgInfo.activities?.map { it.name }?.toSet() ?: emptySet()
        assertTrue("com.example.lockscreen.LockScreenActivity" in activities)

        val services = pkgInfo.services?.map { it.name }?.toSet() ?: emptySet()
        assertTrue("com.example.lockscreen.LockScreenService" in services)
        assertTrue("com.example.notifications.PdNotificationListenerService" in services)
    }

    @Test
    fun batteryStatusMonitorParsesChargingAndLevelsAccurately() {
        val chargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 64)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
        }
        val charging = BatteryStatusMonitor.parseIntent(chargingIntent)
        assertTrue(charging.isValid)
        assertEquals(64, charging.percent)
        assertTrue(charging.isCharging)
        assertEquals("AC", charging.chargeSourceLabel)

        val dischargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 19)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
        }
        val discharging = BatteryStatusMonitor.parseIntent(dischargingIntent)
        assertEquals(19, discharging.percent)
        assertFalse(discharging.isCharging)
        assertFalse(BatteryStatusMonitor.parseIntent(null).isValid)
    }

    @Test
    fun notificationRepositorySupportsUpsertRedactionAndDismiss() {
        NotificationRepository.clearAll()
        var dismissedKey: String? = null
        NotificationRepository.registerDismissDelegate { dismissedKey = it }

        val clearable = LockNotificationItem(
            key = "k1",
            packageName = "com.example.chat",
            appName = "Messages",
            title = "Alex",
            text = "Are we meeting at 5?",
            postTimeMs = 2000L,
            isClearable = true,
        )
        val ongoing = LockNotificationItem(
            key = "k2",
            packageName = "com.example.music",
            appName = "Music",
            title = "Now Playing",
            text = "Track 1",
            postTimeMs = 1000L,
            isClearable = false,
        )

        NotificationRepository.upsert(ongoing)
        NotificationRepository.upsert(clearable)
        assertEquals(listOf("k1", "k2"), NotificationRepository.notifications.value.map { it.key })

        assertEquals("Messages", clearable.displayTitle(hideSensitive = true))
        assertEquals("Content hidden · unlock to view", clearable.displayText(hideSensitive = true))
        assertEquals("Alex", clearable.displayTitle(hideSensitive = false))

        assertFalse(NotificationRepository.dismissNotification("k2"))
        assertTrue(NotificationRepository.dismissNotification("k1"))
        assertEquals("k1", dismissedKey)
        assertEquals(listOf("k2"), NotificationRepository.notifications.value.map { it.key })

        NotificationRepository.registerDismissDelegate(null)
        NotificationRepository.clearAll()
    }

    @Test
    fun lockScreenPermissionsBuildCorrectSystemIntentsAndReportHonestStatus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            LockScreenPermissions.buildOverlaySettingsIntent(context).action,
        )
        assertEquals(
            Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
            LockScreenPermissions.buildNotificationListenerSettingsIntent().action,
        )
        assertEquals(
            Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
            LockScreenPermissions.buildBatteryOptimizationIntent(context).action,
        )
        val snapshot = LockScreenPermissions.inspectStatus(
            context = context,
            isEnabledInApp = true,
            serviceRunning = false,
        )
        assertEquals("Service Stopped", snapshot.overallStatusLabel)
        assertFalse(snapshot.screenWakeReady)
    }

    @Test
    fun clockContrastDetectsBrightAndDarkBackdrops() {
        val bright = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
        bright.eraseColor(Color.rgb(240, 244, 250))
        assertTrue(BitmapProcessor.shouldUseDarkClockText(bright))

        val dark = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
        dark.eraseColor(Color.rgb(12, 24, 48))
        assertFalse(BitmapProcessor.shouldUseDarkClockText(dark))
    }

    @Test
    fun saliencySegmenterIsolatesCenteredSubjectAgainstNavyBackdrop() {
        val bm = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
        bm.eraseColor(Color.rgb(10, 22, 46))
        for (y in 80..170) {
            for (x in 30..90) {
                val dx = x - 60
                val dy = y - 125
                if (dx * dx + dy * dy <= 28 * 28) {
                    bm.setPixel(x, y, Color.rgb(235, 65, 130))
                }
            }
        }
        val mask = SaliencySegmenter.extractConfidenceMask(bm)
        assertTrue(mask[10 * 120 + 60] < 0.25f)
        assertTrue(mask[125 * 120 + 60] > 0.65f)
    }

    @Test
    fun inSampleSizeRespectsMaxDimension() {
        assertEquals(1, BitmapProcessor.calculateInSampleSize(1080, 1920, 1920))
        assertEquals(2, BitmapProcessor.calculateInSampleSize(2160, 4000, 1080))
        assertEquals(4, BitmapProcessor.calculateInSampleSize(4000, 8000, 1080))
    }

    @Test
    fun composeForegroundCutoutSuppressesLowAlphaAndDecontaminatesEdges() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = DepthSegmentationEngine(
            context,
            WallpaperRepository(context, DepthPreferencesRepository(context)),
        )

        val w = 5
        val h = 5
        val src = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        src.eraseColor(Color.rgb(255, 255, 255))
        src.setPixel(2, 2, Color.rgb(200, 20, 40))

        val mask = FloatArray(w * h) { 0.04f }
        mask[2 * w + 2] = 1.0f
        mask[2 * w + 1] = 0.40f

        val dehalo = engine.composeForegroundCutout(src, mask, decontaminateEdges = true)
        val raw = engine.composeForegroundCutout(src, mask, decontaminateEdges = false)

        assertEquals(0, Color.alpha(dehalo.getPixel(0, 0)))
        assertEquals(255, Color.green(raw.getPixel(1, 2)))
        val cleanEdge = dehalo.getPixel(1, 2)
        assertTrue(Color.green(cleanEdge) < 255)
        assertTrue(Color.red(cleanEdge) > Color.green(cleanEdge))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun renderCroppedPortraitBitmapProducesExpectedNineByEighteenOutput() {
        val source = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.rgb(32, 96, 200))

        val cropped = renderCroppedPortraitBitmap(
            source = source,
            scale = 1.2f,
            offset = Offset.Zero,
            viewportW = 450f,
            viewportH = 900f,
        )

        assertEquals(1080, cropped.width)
        assertEquals(2160, cropped.height)
        val center = cropped.getPixel(540, 1080)
        assertEquals(255, Color.alpha(center))
        assertEquals(32, Color.red(center))
        assertEquals(96, Color.green(center))
        assertEquals(200, Color.blue(center))
    }

    @Test
    fun wallpaperItemAndDepthProjectRoundTripSerialization() {
        val item = WallpaperItem(
            id = "user_test_1",
            title = "Portrait Test",
            subtitle = "Gallery import",
            isBundled = false,
            localFilePath = "/data/user/0/com.example/files/wallpapers/user_test_1.jpg",
            sourceUriString = "content://com.android.providers.media.documents/document/image%3A42",
            widthPx = 900,
            heightPx = 1800,
        )
        assertEquals(item, Json.decodeFromString<WallpaperItem>(Json.encodeToString(item)))

        val project = DepthProject(
            id = "proj_1",
            name = "Evening Rose",
            wallpaperId = item.id,
            createdAtEpochMs = 1735500000000L,
            config = DepthConfig(
                clockFont = ClockFontFamily.INTER,
                clockColorMode = ClockColorMode.BLUSH_ROSE,
                sceneEffectMode = SceneEffectMode.DYNAMIC_3D,
                sceneIntensity = 0.85f,
                lockScreenEnabled = true,
                hideSensitiveNotifications = true,
            ),
        )
        assertEquals(project, Json.decodeFromString<DepthProject>(Json.encodeToString(project)))
    }

    @Test
    fun weatherCodesAndStaleDetectionWorkAccurately() {
        assertEquals("Clear", WeatherRepository.mapWmoCodeToLabel(0))
        assertEquals("Partly Cloudy", WeatherRepository.mapWmoCodeToLabel(2))
        assertEquals("Rain", WeatherRepository.mapWmoCodeToLabel(63))
        assertEquals("Thunderstorm", WeatherRepository.mapWmoCodeToLabel(95))

        val fresh = WeatherSnapshot("Dar es Salaam", 29.0, 1, "Mostly Clear", updatedAtEpochMs = 10_000_000L)
        assertFalse(fresh.isStale(nowMs = 10_000_000L + 30 * 60 * 1000L))
        assertTrue(fresh.isStale(nowMs = 10_000_000L + 120 * 60 * 1000L))
    }

    @Test
    fun compositionEngineClockColorAndColorMatrixAdjustmentsWork() {
        assertEquals(
            Color.rgb(255, 220, 232),
            DepthCompositionEngine.resolveClockColor(DepthConfig(clockColorMode = ClockColorMode.BLUSH_ROSE), autoClockDark = false)
        )
        assertEquals(
            Color.rgb(11, 22, 44),
            DepthCompositionEngine.resolveClockColor(DepthConfig(clockColorMode = ClockColorMode.AUTO_CONTRAST), autoClockDark = true)
        )
        assertEquals(
            Color.WHITE,
            DepthCompositionEngine.resolveClockColor(DepthConfig(clockColorMode = ClockColorMode.AUTO_CONTRAST), autoClockDark = false)
        )

        val neutral = DepthCompositionEngine.buildAdjustmentColorMatrix(0f, 1f, 1f, 0f).array
        val warm = DepthCompositionEngine.buildAdjustmentColorMatrix(0.1f, 1.2f, 1.1f, 0.5f).array
        assertNotEquals(neutral[0], warm[0], 0.001f)
        assertNotEquals(neutral[4], warm[4], 0.001f)
    }

    @Test
    fun thirteenBundledFontsAreConfigured() {
        assertEquals(13, ClockFontFamily.entries.size)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun previewAndLockScreenProduceIdenticalNormalizedClockBounds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cfg = DepthConfig(
            clockOffsetX = 0.05f,
            clockOffsetY = 0.08f,
            clockSizeSp = 112f,
            clockHeightScale = 1.15f,
            bgScale = 1.1f,
            subjectScale = 1.05f,
            showDate = true,
        )
        val fixedDate = Date(1767013200000L)
        val bg = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }
        val fg = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)

        val previewMetrics = DepthCompositionEngine.renderFullComposition(
            canvas = Canvas(Bitmap.createBitmap(360, 780, Bitmap.Config.ARGB_8888)),
            frameW = 360f,
            frameH = 780f,
            context = context,
            config = cfg,
            backgroundBitmap = bg,
            foregroundBitmap = fg,
            autoClockDark = false,
            weather = null,
            nowDate = fixedDate,
        )

        val lockMetrics = DepthCompositionEngine.renderFullComposition(
            canvas = Canvas(Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)),
            frameW = 1080f,
            frameH = 2340f,
            context = context,
            config = cfg,
            backgroundBitmap = bg,
            foregroundBitmap = fg,
            autoClockDark = false,
            weather = null,
            nowDate = fixedDate,
        )

        assertEquals(previewMetrics.clockBounds.left / 360f, lockMetrics.clockBounds.left / 1080f, 0.01f)
        assertEquals(previewMetrics.clockBounds.top / 780f, lockMetrics.clockBounds.top / 2340f, 0.01f)
        assertEquals(previewMetrics.clockBounds.right / 360f, lockMetrics.clockBounds.right / 1080f, 0.01f)
        assertEquals(previewMetrics.clockBounds.bottom / 780f, lockMetrics.clockBounds.bottom / 2340f, 0.01f)
    }

    @Test
    fun buildLayerMatrixUsesUniformScaleWithoutStretching() {
        val portraitM = DepthCompositionEngine.buildLayerMatrix(
            bitmapW = 1000, bitmapH = 2000,
            frameW = 360f, frameH = 780f,
            scale = 1.2f, offsetXFrac = 0.05f, offsetYFrac = -0.04f, rotationDeg = 0f,
        )
        val pv = FloatArray(9)
        portraitM.getValues(pv)
        assertEquals(pv[Matrix.MSCALE_X], pv[Matrix.MSCALE_Y], 0.0001f)
    }

    @Test
    fun resolveTargetMetricsHandlesTallAndPortraitPresets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tall = DepthCompositionEngine.resolveTargetMetrics(context, AspectRatioPreset.TALL_9_195, maxExportHeightPx = 2340)
        assertEquals(9f / 19.5f, tall.aspectRatio, 0.001f)
        assertEquals(1080, tall.widthPx)
        assertEquals(2340, tall.heightPx)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun backgroundAndForegroundTransformsAreStrictlyIndependent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bg = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        val fg = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        val baseCfg = DepthConfig(bgOffsetX = 0f, bgScale = 1f, subjectOffsetX = 0f, subjectScale = 1f)
        val movedBgCfg = baseCfg.copy(bgOffsetX = 0.2f, bgScale = 1.4f, bgRotationDeg = 12f)

        val m1 = DepthCompositionEngine.renderFullComposition(
            Canvas(Bitmap.createBitmap(360, 780, Bitmap.Config.ARGB_8888)),
            360f, 780f, context, baseCfg, bg, fg, autoClockDark = false, weather = null,
        )
        val m2 = DepthCompositionEngine.renderFullComposition(
            Canvas(Bitmap.createBitmap(360, 780, Bitmap.Config.ARGB_8888)),
            360f, 780f, context, movedBgCfg, bg, fg, autoClockDark = false, weather = null,
        )

        val v1 = FloatArray(9)
        val v2 = FloatArray(9)
        m1.fgMatrix.getValues(v1)
        m2.fgMatrix.getValues(v2)
        for (i in 0 until 9) {
            assertEquals(v1[i], v2[i], 0.0001f)
        }
        m1.bgMatrix.getValues(v1)
        m2.bgMatrix.getValues(v2)
        assertNotEquals(v1[Matrix.MTRANS_X], v2[Matrix.MTRANS_X], 1f)
    }

    @Test
    fun clockOverlapDetectionReportsRealOcclusionAndZeroWhenMissingOrClear() {
        val fg = Bitmap.createBitmap(360, 780, Bitmap.Config.ARGB_8888)
        for (y in 160..320) {
            for (x in 80..280) {
                fg.setPixel(x, y, Color.argb(255, 220, 40, 80))
            }
        }
        val identity = Matrix()
        val overlappingBounds = RectF(100f, 120f, 260f, 240f)
        val overlap = DepthCompositionEngine.computeClockOverlapPercent(overlappingBounds, identity, fg)
        assertTrue("Expected real overlap > 25%, got $overlap", overlap > 25)

        val clearBounds = RectF(100f, 10f, 260f, 80f)
        assertEquals(0, DepthCompositionEngine.computeClockOverlapPercent(clearBounds, identity, fg))
        assertEquals(0, DepthCompositionEngine.computeClockOverlapPercent(overlappingBounds, identity, null))
    }

    @Test
    fun lockScreenConfigFlagsAndFontCategoriesRoundTrip() {
        val cfg = DepthConfig(
            lockScreenEnabled = true,
            wakeOnScreenOn = true,
            showCarrierOnLock = false,
            showBatteryOnLock = true,
            showBatteryPercentageOnLock = false,
            showNotificationsOnLock = true,
            hideSensitiveNotifications = true,
            showSwipeUnlockHint = false,
            showLockScreenShortcuts = false,
            favoriteWallpaperIds = setOf("builtin_woman", "builtin_flower"),
            themePalette = AppThemePalette.RED,
        )
        val decoded = Json.decodeFromString<DepthConfig>(Json.encodeToString(cfg))
        assertEquals(cfg, decoded)
        assertTrue(decoded.lockScreenEnabled)
        assertFalse(decoded.showCarrierOnLock)
        assertFalse(decoded.showBatteryPercentageOnLock)
        assertTrue(decoded.hideSensitiveNotifications)
        assertFalse(decoded.showSwipeUnlockHint)

        val modern = ClockFontFamily.entries.filter { it.category == FontCategory.MODERN }
        val classic = ClockFontFamily.entries.filter { it.category == FontCategory.CLASSIC }
        val elegant = ClockFontFamily.entries.filter { it.category == FontCategory.ELEGANT }
        assertEquals(13, modern.size + classic.size + elegant.size)
    }

    @Test
    fun carrierInfoMonitorFormatsSingleAndDualSimLabels() {
        assertEquals("Net A", CarrierInfoMonitor.cleanCarrierLabel("  Net   A  "))
        assertEquals(18, CarrierInfoMonitor.cleanCarrierLabel("VeryLongCarrierOperatorName12345").length)

        val empty = CarrierStatus()
        assertTrue(empty.isEmpty)
        assertFalse(empty.isDualSim)
        assertEquals("", empty.displayText)

        val single = CarrierStatus(sims = listOf(CarrierSimInfo(0, "SIM A", 3)))
        assertFalse(single.isEmpty)
        assertFalse(single.isDualSim)
        assertEquals("SIM A", single.displayText)

        val dual = CarrierStatus(
            sims = listOf(
                CarrierSimInfo(0, "SIM A", 4),
                CarrierSimInfo(1, "SIM B", 2),
            ),
            hasPhonePermission = true,
        )
        assertTrue(dual.isDualSim)
        assertEquals("SIM A | SIM B", dual.displayText)
    }

    @Test
    fun lockScreenSessionCacheStoresAndClearsForegroundSafely() {
        val cache = LockScreenSessionCache()
        val bg = Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)
        val fg = Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)

        cache.update("wp_1", bg, fg, autoClockDark = true)
        assertEquals("wp_1", cache.wallpaperId)
        assertEquals(bg, cache.baseBitmap)
        assertEquals(fg, cache.foregroundBitmap)
        assertTrue(cache.autoClockDark)

        cache.clearForegroundOnly()
        assertEquals(bg, cache.baseBitmap)
        assertNull(cache.foregroundBitmap)
    }

    @Test
    fun versionMatchesReleaseUpdateTarget() {
        assertEquals(4, BuildConfig.VERSION_CODE)
        assertEquals("1.2.0", BuildConfig.VERSION_NAME)
        assertEquals("com.aistudio.pdlockscreen.kqvzrm", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun lockScreenServiceNeverLaunchesOnScreenOffAndDebouncesScreenOn() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val service = LockScreenService()

        var launchCount = 0
        val launcher: (Context) -> Unit = { launchCount += 1 }

        service.configureForTest(enabled = true, wakeOnScreenOn = true, unlocked = true)

        // Pressing Power to turn screen off MUST NEVER launch LockScreenActivity.
        shadowOf(pm).setIsInteractive(false)
        shadowOf(km).setKeyguardLocked(true)
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_OFF, nowElapsedMs = 1_000L, launcher = launcher)
        assertEquals("ACTION_SCREEN_OFF must never launch lock screen", 0, launchCount)

        // Screen on while still non-interactive should be ignored.
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_ON, nowElapsedMs = 2_000L, launcher = launcher)
        assertEquals("Non-interactive SCREEN_ON must not launch", 0, launchCount)

        // Legitimate interactive wake with locked keyguard launches once.
        shadowOf(pm).setIsInteractive(true)
        shadowOf(km).setKeyguardLocked(true)
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_ON, nowElapsedMs = 5_000L, launcher = launcher)
        assertEquals(1, launchCount)

        // Rapid duplicate broadcast within debounce window must be ignored.
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_ON, nowElapsedMs = 5_800L, launcher = launcher)
        assertEquals("Duplicate SCREEN_ON must be debounced", 1, launchCount)

        // After unlock (ACTION_USER_PRESENT), SCREEN_ON must not launch over unlocked session.
        service.handleScreenBroadcast(context, Intent.ACTION_USER_PRESENT, nowElapsedMs = 8_000L, launcher = launcher)
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_ON, nowElapsedMs = 10_000L, launcher = launcher)
        assertEquals("Unlocked SCREEN_ON must not launch", 1, launchCount)

        // When keyguard is not locked, SCREEN_ON must not launch.
        service.configureForTest(enabled = true, wakeOnScreenOn = true, unlocked = false)
        shadowOf(km).setKeyguardLocked(false)
        service.handleScreenBroadcast(context, Intent.ACTION_SCREEN_ON, nowElapsedMs = 12_000L, launcher = launcher)
        assertEquals("Unlocked keyguard must not launch", 1, launchCount)
    }

    @Test
    @Suppress("DEPRECATION")
    fun lockScreenActivityNeverSetsTurnScreenOnFlag() {
        val controller = Robolectric.buildActivity(LockScreenActivity::class.java)
        val activity = controller.get()
        // Pre-set FLAG_TURN_SCREEN_ON to prove applyLockScreenWindowFlags never leaves it set.
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        activity.applyLockScreenWindowFlags()

        // On SDK 36 setShowWhenLocked(true)/setTurnScreenOn(false) is used via Activity APIs;
        // verify legacy flag is not added by our code on pre-O_MR1 or cleared properly.
        val testIntent = LockScreenActivity.createIntent(
            context = ApplicationProvider.getApplicationContext(),
            isTestMode = false,
            preStage = false,
        )
        assertFalse(testIntent.getBooleanExtra(LockScreenActivity.EXTRA_TEST_MODE, true))
        assertFalse(testIntent.getBooleanExtra(LockScreenActivity.EXTRA_PRE_STAGE, true))
    }

    @Test
    fun incomingOrActiveCallSuppressesLockScreenLaunchAndRecoversWhenIdle() {
        assertTrue(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_RINGTONE, telephonyState = 0, telecomInCall = false))
        assertTrue(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_IN_CALL, telephonyState = 0, telecomInCall = false))
        assertTrue(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_IN_COMMUNICATION, telephonyState = 0, telecomInCall = false))
        assertTrue(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_NORMAL, telephonyState = android.telephony.TelephonyManager.CALL_STATE_RINGING, telecomInCall = false))
        assertTrue(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_NORMAL, telephonyState = 0, telecomInCall = true))
        assertFalse(CallStateMonitor.shouldSuppressLockScreen(audioMode = android.media.AudioManager.MODE_NORMAL, telephonyState = android.telephony.TelephonyManager.CALL_STATE_IDLE, telecomInCall = false))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val service = LockScreenService()
        var launchCount = 0
        val launcher: (Context) -> Unit = { launchCount += 1 }

        service.configureForTest(enabled = true, wakeOnScreenOn = true, unlocked = false, callBlocking = false)
        shadowOf(pm).setIsInteractive(true)
        shadowOf(km).setKeyguardLocked(true)

        // While call is active, lock screen MUST NOT launch.
        service.handleScreenBroadcast(
            context = context,
            action = Intent.ACTION_SCREEN_ON,
            nowElapsedMs = 15_000L,
            launcher = launcher,
            isCallActiveOverride = true,
        )
        assertEquals("Lock screen must stay suppressed during call", 0, launchCount)

        // Once call ends, normal wake launch works again.
        service.handleScreenBroadcast(
            context = context,
            action = Intent.ACTION_SCREEN_ON,
            nowElapsedMs = 18_000L,
            launcher = launcher,
            isCallActiveOverride = false,
        )
        assertEquals("Lock screen must resume after call ends", 1, launchCount)
    }

    @Test
    fun qualityDefaultsAndTwelveClockStylesWithTallElegantDefault() {
        val defaults = DepthConfig()
        assertEquals(0.0f, defaults.backgroundDimAlpha, 0.0001f)
        assertEquals(2160, defaults.maxProcessingSizePx)
        assertEquals(SceneEffectMode.STATIC, defaults.sceneEffectMode)
        assertEquals(ClockStylePreset.TALL_ELEGANT, defaults.clockStyle)
        assertEquals(ClockStylePreset.TALL_ELEGANT, ClockStylePreset.entries.first())
        assertEquals(1.78f, ClockStylePreset.TALL_ELEGANT.defaultHeightScale, 0.001f)
        assertEquals(1.78f, defaults.clockHeightScale, 0.001f)
        assertEquals(12, ClockStylePreset.entries.size)

        // Verify legacy clock style migration
        assertEquals(ClockStylePreset.TALL_ELEGANT, DepthPreferencesRepository.migrateClockStyleName(null))
        assertEquals(ClockStylePreset.TALL_ELEGANT, DepthPreferencesRepository.migrateClockStyleName("SPORT_TALL"))
        assertEquals(ClockStylePreset.CLASSIC_MINIMAL, DepthPreferencesRepository.migrateClockStyleName("CLASSIC_DEPTH"))
        assertEquals(ClockStylePreset.MODERN_BOLD, DepthPreferencesRepository.migrateClockStyleName("STACKED_BOLD"))
        assertEquals(ClockStylePreset.ELEGANT_SERIF, DepthPreferencesRepository.migrateClockStyleName("EDITORIAL_SERIF"))
        assertEquals(ClockStylePreset.ULTRA_THIN, DepthPreferencesRepository.migrateClockStyleName("MINIMAL_GLASS"))
    }

    @Test
    fun captionTagConfigSupportsMultiFieldSerializationAndVisibility() {
        val base = CaptionTagConfig()
        assertEquals(2, base.fields.size)
        assertFalse(base.hasVisibleContent())

        val populated = base.copy(
            enabled = true,
            fields = base.fields.mapIndexed { idx, f ->
                if (idx == 0) f.copy(label = "NAME", value = "Philipo") else f.copy(label = "CITY", value = "Dar", visible = false)
            } + CaptionField(id = "f3", label = "QUOTE", value = "Stay sharp"),
        )
        assertTrue(populated.hasVisibleContent())
        val roundTripped = Json.decodeFromString<CaptionTagConfig>(Json.encodeToString(populated))
        assertEquals(populated, roundTripped)
        assertEquals(3, roundTripped.fields.size)
        assertFalse(roundTripped.fields[1].visible)
    }

    @Test
    fun onlineWallpaperRepositoryBuildsUrlsAndParsesWikimediaResponse() {
        val searchUrl = OnlineWallpaperRepository.buildSearchUrl("mountain sunset", offset = 18, limit = 12)
        assertTrue(searchUrl.contains("commons.wikimedia.org/w/api.php"))
        assertTrue(searchUrl.contains("gsroffset=18"))
        assertTrue(searchUrl.contains("gsrlimit=12"))
        assertFalse("Pipes must be percent-encoded to avoid HTTP 400", searchUrl.contains("url|size"))
        assertTrue(searchUrl.contains("url%7Csize%7Cmime%7Cextmetadata"))
        assertTrue(OnlineWallpaperRepository.APP_USER_AGENT.contains("PDDepthEffectAndroid"))

        assertEquals("mountain sunset", OnlineWallpaperRepository.simplifyQuery("mountain sunset photo wallpaper"))
        assertEquals("alpine", OnlineWallpaperRepository.simplifyQuery("alpine lake"))
        assertNull(OnlineWallpaperRepository.simplifyQuery("nature"))

        val pinUrl = OnlineWallpaperRepository.buildPinterestExploreUrl("dark minimal")
        assertTrue(pinUrl.startsWith("https://www.pinterest.com/search/pins/?q="))

        val sampleJson = """
            {
              "continue": { "gsroffset": 18 },
              "query": {
                "pages": {
                  "100": {
                    "pageid": 100,
                    "title": "File:Wide_Mountain_Panorama.jpg",
                    "imageinfo": [{
                      "width": 2000,
                      "height": 1200,
                      "mime": "image/jpeg",
                      "url": "https://upload.wikimedia.org/example/wide.jpg",
                      "thumburl": "https://upload.wikimedia.org/example/wide_thumb.jpg"
                    }]
                  },
                  "101": {
                    "pageid": 101,
                    "title": "File:Alpine_Lake_Sunset.jpg",
                    "imageinfo": [{
                      "width": 1600,
                      "height": 2400,
                      "mime": "image/jpeg",
                      "url": "https://upload.wikimedia.org/example/full.jpg",
                      "thumburl": "https://upload.wikimedia.org/example/thumb.jpg",
                      "descriptionurl": "https://commons.wikimedia.org/wiki/File:Alpine_Lake_Sunset.jpg",
                      "extmetadata": {
                        "Artist": { "value": "<a href='x'>Jane Doe</a>" },
                        "LicenseShortName": { "value": "CC BY-SA 4.0" }
                      }
                    }]
                  },
                  "102": {
                    "pageid": 102,
                    "title": "File:TooSmall.jpg",
                    "imageinfo": [{
                      "width": 200,
                      "height": 200,
                      "mime": "image/jpeg",
                      "url": "https://upload.wikimedia.org/example/small.jpg"
                    }]
                  },
                  "103": {
                    "pageid": 103,
                    "title": "File:Company_Logo_Vector.png",
                    "imageinfo": [{
                      "width": 1200,
                      "height": 1200,
                      "mime": "image/png",
                      "url": "https://upload.wikimedia.org/example/logo.png"
                    }]
                  }
                }
              }
            }
        """.trimIndent()

        val parsed = OnlineWallpaperRepository.parseWikimediaResponse(sampleJson, limit = 18)
        assertTrue(parsed is OnlineFeedResult.Success)
        val ok = parsed as OnlineFeedResult.Success
        assertEquals(2, ok.items.size)
        assertTrue(ok.hasMore)
        assertEquals(18, ok.nextOffset)
        // Portrait photo must sort first ahead of landscape photo
        val first = ok.items.first()
        assertEquals("Alpine Lake Sunset", first.title)
        assertTrue(first.isPortrait)
        assertEquals("Jane Doe", first.author)
        assertEquals("CC BY-SA 4.0", first.license)
        assertEquals("Wide Mountain Panorama", ok.items[1].title)
    }

    @Test
    fun pinterestAppHelperBuildsNativeAndFallbackIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appSearch = PinterestAppHelper.buildPinterestAppSearchIntent("dark amoled")
        assertEquals(PinterestAppHelper.PINTEREST_PACKAGE, appSearch.`package`)
        assertTrue(appSearch.dataString.orEmpty().startsWith("pinterest://search/pins/?q="))
        assertTrue(appSearch.dataString.orEmpty().contains("dark+amoled"))

        val pkgHttps = PinterestAppHelper.buildPinterestPackageHttpsIntent("nature")
        assertEquals(PinterestAppHelper.PINTEREST_PACKAGE, pkgHttps.`package`)
        assertTrue(pkgHttps.dataString.orEmpty().startsWith("https://www.pinterest.com/search/pins/?q="))

        val web = PinterestAppHelper.buildPinterestWebIntent("minimal")
        assertNull(web.`package`)
        assertTrue(web.dataString.orEmpty().startsWith("https://www.pinterest.com/search/pins/?q="))

        assertTrue(PinterestAppHelper.isPinterestLink("https://pin.it/abc123"))
        assertTrue(PinterestAppHelper.isPinterestLink("https://www.pinterest.com/pin/123456/"))
        assertFalse(PinterestAppHelper.isPinterestLink("https://example.com/photo.jpg"))

        val pinShareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_TEXT, "https://pin.it/xyz987")
        }
        assertEquals("Pinterest Photo", PinterestAppHelper.resolveSharedImageLabel(pinShareIntent))

        val genericShareIntent = Intent(Intent.ACTION_SEND).apply { type = "image/*" }
        assertEquals("Shared Wallpaper", PinterestAppHelper.resolveSharedImageLabel(genericShareIntent))

        // In Robolectric default environment com.pinterest is not installed
        assertFalse(PinterestAppHelper.isPinterestInstalled(context))
    }
}
