package br.com.conferirimovel

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkTheme = isSystemInDarkTheme()
            // Reaplique o contraste depois de uma troca de tema ou quando a janela retomar o foco.
            if (LocalWindowInfo.current.isWindowFocused) {
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = !darkTheme
                }
            }
            InspectionTheme(darkTheme) { InspectionApp() }
        }
    }
}

@Composable
fun InspectionTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) darkColorScheme(
        primary = Color(0xFF98DFC9), onPrimary = Color(0xFF00382E),
        background = Color(0xFF101916), surface = Color(0xFF101916),
        onSurface = Color(0xFFECF4EF), onBackground = Color(0xFFECF4EF),
        onSurfaceVariant = Color(0xFFBFCEC7), surfaceVariant = Color(0xFF283F38),
        primaryContainer = Color(0xFF174C40), onPrimaryContainer = Color(0xFFCCF6E8),
        tertiaryContainer = Color(0xFF702E0F), onTertiaryContainer = Color(0xFFFFE5D3),
        outline = Color(0xFF97A9A1)
    ) else lightColorScheme(
        primary = Color(0xFF005242), onPrimary = Color.White,
        background = Color(0xFFFCF9F3), surface = Color(0xFFFCF9F3),
        onBackground = Color(0xFF14231F), onSurface = Color(0xFF14231F),
        onSurfaceVariant = Color(0xFF455A52), surfaceVariant = Color(0xFFE8F1ED),
        primaryContainer = Color(0xFFD7F1E6), onPrimaryContainer = Color(0xFF003B30),
        tertiaryContainer = Color(0xFFFFE3CE), onTertiaryContainer = Color(0xFF752F05),
        outline = Color(0xFF61756C)
    )
    val base = Typography()
    val type = Typography(
        bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 18.sp, lineHeight = 25.sp),
        titleMedium = base.titleMedium.copy(fontSize = 19.sp, lineHeight = 26.sp),
        labelLarge = base.labelLarge.copy(fontSize = 17.sp, lineHeight = 22.sp)
    )
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}

@Composable
fun InspectionApp(vm: InspectionViewModel = viewModel()) {
    val route by vm.route.collectAsStateWithLifecycle()
    val (screen, currentId, roomId, itemId) = route
    val i = vm.entries.find { it.id == currentId }
    val room = i?.rooms?.find { it.id == roomId }
    val item = room?.items?.find { it.id == itemId }
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    fun copy(value: String) {
        val clip = ClipData.newPlainText("Texto da vistoria", value)
        clip.description.extras = android.os.PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        checkNotNull(context.getSystemService(ClipboardManager::class.java)).setPrimaryClip(clip)
        vm.notice = "Texto copiado. Cole no canal indicado."
    }
    fun back() {
        when (screen) {
            "item" -> vm.go("room", currentId, roomId)
            "room", "reports", "settings" -> vm.go("overview", currentId)
            else -> vm.go("home")
        }
    }
    BackHandler(screen != "home") { if (!vm.busy) back() }
    LifecycleResumeEffect(Unit) {
        vm.refreshDay()
        onPauseOrDispose { }
    }
    LaunchedEffect(vm.pendingShare) {
        vm.pendingShare?.let { request ->
            vm.pendingShare = null
            try {
                context.startActivity(request)
            } catch (_: ActivityNotFoundException) {
                vm.notice = "Nenhum aplicativo compatível. Salve uma cópia."
            } catch (_: SecurityException) {
                vm.notice = "O aplicativo não conseguiu abrir o documento."
            }
        }
    }
    LaunchedEffect(vm.notice) {
        vm.notice?.let { text ->
            snack.showSnackbar(text, withDismissAction = true)
            if (vm.notice == text) vm.notice = null
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(snack) }) { insets ->
        Box(Modifier.fillMaxSize().padding(insets).imePadding(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                key(screen, currentId, roomId, itemId) {
                    when {
                        screen == "new" || (screen == "settings" && i != null) ->
                            Settings(if (screen == "new") null else i, ::back) { created ->
                                vm.save(created) { vm.go("overview", created.id) }
                            }
                        screen == "home" || i == null -> Home(vm,
                            create = { vm.go("new") },
                            onOpen = { vm.go("overview", it.id) })
                        screen == "reports" -> Review(i, vm, ::back, ::copy)
                        screen == "item" && room != null && item != null ->
                            Editor(vm, i, room, item, ::back, ::copy) { changed ->
                                vm.save(i.replace(changed)) {
                                    val next = room.items.drop(room.items.indexOf(item) + 1)
                                        .firstOrNull { it.condition == Condition.PENDING }
                                    if (next == null) back() else vm.go("item", i.id, room.id, next.id)
                                }
                            }
                        screen == "room" && room != null -> RoomView(i, room, vm, ::back) {
                            vm.go("item", i.id, room.id, it.id)
                        }
                        else -> Overview(i, vm, ::back,
                            settings = { vm.go("settings", i.id) },
                            onOpen = { vm.go("room", i.id, it.id) },
                            reports = { vm.go("reports", i.id) },
                            deleted = { vm.go("home") })
                    }
                }
            }
        }
    }
    if (vm.busy || vm.capturing) Dialog(onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CircularProgressIndicator(Modifier.size(28.dp))
                Text("Aguarde…")
            }
        }
    }
}
