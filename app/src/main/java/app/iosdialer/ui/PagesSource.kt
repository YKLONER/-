package app.iosdialer.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.iosdialer.PhoneViewModel
import app.iosdialer.RecentsItem
import app.iosdialer.data.Contact
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSectionTitle

/** 通讯录页：分组列表 + 源码行组件。 */
@Composable
fun ContactsPageSource(
    vm: PhoneViewModel,
    contacts: List<Contact>,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onCall: (String) -> Unit,
) {
    if (android.Manifest.permission.READ_CONTACTS !in vm.permissions.value) {
        PageHint(
            title = "需要访问通讯录",
            message = "允许后这里会显示你的联系人并支持搜索。",
            headerPadding = headerPadding,
            actionLabel = "允许访问",
            onAction = { vm.requestPermissions() },
        )
        return
    }
    if (contacts.isEmpty()) {
        val searching = vm.searchQuery.collectAsStateWithLifecycle().value.isNotEmpty()
        PageHint(
            title = "没有联系人",
            message = if (searching) "没有匹配的联系人。" else "通讯录是空的，或者还没有同步。",
            headerPadding = headerPadding,
        )
        return
    }
    val grouped = remember(contacts) { groupContacts(contacts) }
    val expanded by vm.expandedContact.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    DialerPage(
        // 通讯录加大标题：标题放进原有顶部留白里，不额外压低列表位置（topExtra 仍为 0）。
        title = "通讯录",
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
        topExtra = 0.dp,
        blurBandHeight = 31.dp,
    ) {
        grouped.forEach { (letter, list) ->
            item("g-$letter") {
                GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    list.forEach { c ->
                        ContactRowSource(
                            contact = c,
                            expanded = expanded == c.id,
                            onToggle = { vm.expandedContact.value = if (expanded == c.id) null else c.id },
                            onCall = onCall,
                        )
                    }
                }
            }
        }
    }
}

/** 搜索页：源码列表 + 行组件。 */
@Composable
fun SearchPageSource(
    query: String,
    contacts: List<Contact>,
    recents: List<RecentsItem.Entry>,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onAddContact: () -> Unit,
) {
    val colors = LocalGlassColors.current
    if (query.isBlank()) {
        PageHint(
            title = "搜索",
            message = "输入姓名或号码，查找联系人与通话记录",
            headerPadding = headerPadding,
            actionLabel = "新建联系人",
            onAction = onAddContact,
        )
        return
    }
    val listState = rememberLazyListState()

    DialerPage(
        title = "搜索",
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
    ) {
        if (contacts.isNotEmpty()) {
            item("h-contacts") {
                GlasmioSectionTitle("联系人", Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
            }
            item("g-contacts") {
                GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    contacts.forEach { c ->
                        val n = c.numbers.firstOrNull()?.number
                        GlasmioListRow(
                            title = c.name,
                            subtitle = n,
                            leading = { ContactAvatar(c) },
                            onClick = if (n != null) ({ onCall(n) }) else null,
                            showDisclosure = false,
                        )
                    }
                }
            }
        }
        if (recents.isNotEmpty()) {
            item("h-recents") {
                GlasmioSectionTitle("通话记录", Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
            }
            item("g-recents") {
                GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    recents.forEach { e ->
                        val type = callTypeOf(e.record)
                        GlasmioListRow(
                            title = e.title,
                            subtitle = e.regionLabel,
                            detail = e.timeLabel,
                            titleColor = if (type.alert) IosRed else androidx.compose.ui.graphics.Color.Unspecified,
                            onClick = { onOpenDetail(e) },
                            showDisclosure = false,
                        )
                    }
                }
            }
        }
        if (contacts.isEmpty() && recents.isEmpty()) {
            item("empty") {
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxWidth().padding(top = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("没有匹配结果", fontSize = 17.sp, color = colors.secondaryContent)
                }
            }
        }
    }
}

/** 设置页：源码分组列表与行组件。 */
@Composable
fun SettingsPageSource(
    vm: PhoneViewModel,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
) {
    val mode by vm.darkMode.collectAsStateWithLifecycle()
    val isDefault by vm.isDefaultDialer.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    DialerPage(
        title = "设置",
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
    ) {
        item("h-look") {
            GlasmioSectionTitle("外观", Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
        }
        item("g-look") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    listOf("跟随系统" to 0, "浅色" to 1, "深色" to 2).forEach { (label, value) ->
                        GlasmioListRow(
                            title = label,
                            detail = if (mode == value) "✓" else null,
                            onClick = { vm.setDarkMode(value) },
                            showDisclosure = false,
                        )
                    }
                }
        }
        item("h-font") {
            GlasmioSectionTitle("字体大小", Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp))
        }
        item("g-font") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                val fs by vm.fontScale.collectAsStateWithLifecycle()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("缩放", fontSize = 16.sp, color = LocalGlassColors.current.content)
                        Spacer(Modifier.weight(1f))
                        Text("${(fs * 100).toInt()}%", fontSize = 15.sp,
                            color = LocalGlassColors.current.secondaryContent)
                    }
                    Spacer(Modifier.height(10.dp))
                    io.github.neoruaa.glasmio.ui.GlasmioSlider(
                        value = fs,
                        onValueChange = { vm.setFontScale(it) },
                        valueRange = 0.8f..1.4f,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("80% 更小 · 100% 默认 · 140% 更大",
                        fontSize = 12.sp, color = LocalGlassColors.current.secondaryContent)
                }
                GlasmioListRow(
                    title = "恢复默认字号",
                    onClick = { vm.setFontScale(1f) },
                    showDisclosure = false,
                )
            }
        }
        item("h-perm") {
            GlasmioSectionTitle("权限", Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp))
        }
        item("g-perm") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val canOverlay = remember {
                    mutableStateOf(runCatching { android.provider.Settings.canDrawOverlays(context) }.getOrDefault(false))
                }
                GlasmioListRow(
                    title = "来电悬浮窗",
                    subtitle = if (canOverlay.value) "已开启，来电可在后台全屏显示" else "未开启时来电界面可能被系统拦下",
                    detail = if (canOverlay.value) "已开启" else "去开启",
                    onClick = {
                        // Android 14 上 SYSTEM_ALERT_WINDOW 只能跳系统特殊权限页手动开启。
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:${context.packageName}"),
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                    showDisclosure = true,
                )
                GlasmioListRow(
                    title = "系统权限",
                    subtitle = "通话记录、通讯录、电话、通知",
                    onClick = { vm.requestPermissions() },
                    showDisclosure = true,
                )
            }
        }
        item("h-glass") {
            GlasmioSectionTitle("液态玻璃", Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp))
        }
        item("g-glass") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                val diffusion by vm.glassDiffusion.collectAsStateWithLifecycle()
                val liquid by vm.liquidGlassEnabled.collectAsStateWithLifecycle()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("强度", fontSize = 16.sp, color = LocalGlassColors.current.content)
                        Spacer(Modifier.weight(1f))
                        Text(
                            when {
                                diffusion < 0.2f -> "清透 ${(diffusion * 100).toInt()}%"
                                diffusion > 0.8f -> "磨砂 ${(diffusion * 100).toInt()}%"
                                else -> "${(diffusion * 100).toInt()}%"
                            },
                            fontSize = 15.sp,
                            color = LocalGlassColors.current.secondaryContent,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    io.github.neoruaa.glasmio.ui.GlasmioSlider(
                        value = diffusion,
                        onValueChange = { vm.setGlassDiffusion(it) },
                        valueRange = 0f..1f,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "0% 最清透，50% 为系统默认，100% 最磨砂。",
                        fontSize = 12.sp,
                        color = LocalGlassColors.current.secondaryContent,
                    )
                }
                GlasmioListRow(
                    title = "液态折射",
                    subtitle = "关闭后只保留模糊，可省电",
                    detail = if (liquid) "开" else "关",
                    onClick = { vm.setLiquidGlassEnabled(!liquid) },
                    showDisclosure = false,
                )
            }
        }
        item("h-call") {
            GlasmioSectionTitle("通话", Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp))
        }
        item("g-call") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    GlasmioListRow(
                        title = if (isDefault) "已是默认电话应用" else "设为默认电话应用",
                        subtitle = if (isDefault) null else "来电与通话中界面也会使用本应用",
                        onClick = if (isDefault) null else ({ vm.becomeDefaultDialer() }),
                        showDisclosure = !isDefault,
                    )
                }
        }
    }
}
