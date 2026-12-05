package com.studybuddy.app

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private const val PAGES = 6

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Onboarding(vm: AppVm) {
    val ctx = LocalContext.current
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    val last = pager.currentPage == PAGES - 1

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color.White, Bg)))
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                if (!last) {
                    Box(
                        Modifier
                            .pressable { scope.launch { pager.animateScrollToPage(PAGES - 1) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("এড়িয়ে যাও", style = T.body.copy(color = Sub)) }
                } else {
                    Spacer(Modifier.height(40.dp))
                }
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (page) {
                        0 -> Page(
                            R.drawable.mascot_stern, "StudyBuddy-তে স্বাগতম!",
                            "আমি তোমার পড়ার সঙ্গী। অপ্রয়োজনীয় রিলস কমিয়ে সময় বাঁচাতে আর বেশি শিখতে আমি পাশে আছি।"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip("⏰ রুটিন"); Chip("🔒 ফোকাস"); Chip("🔔 অ্যালার্ট")
                            }
                        }
                        1 -> Page(
                            R.drawable.mascot_smug, "১. রুটিন বানাও",
                            "\"রুটিন\" ট্যাবে ক্লাস বা পড়ার সময় ঠিক করো। সময় হলে আমি নিজেই মনে করিয়ে দেব।"
                        ) {
                            SbCard {
                                Text("ক্লাস", style = T.title)
                                Text("10:00 AM – 12:00 PM", style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
                                Text("শনি · রবি · সোম · মঙ্গ · বুধ · বৃহ", style = T.sub)
                            }
                        }
                        2 -> Page(
                            R.drawable.mascot_reach, "২. ফোকাস মোড",
                            "ফোকাসের সময় সোশ্যাল মিডিয়া অ্যাপ খুললেই আমি ফোনটা চেয়ে নেব। কোনটা বন্ধ থাকবে, সেটা তুমিই ঠিক করো।"
                        ) {
                            Text("বন্ধ থাকবে", style = T.label.copy(color = Sub))
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("Instagram"); Chip("Facebook"); Chip("TikTok")
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Chip("X"); Chip("YouTube") }
                            Spacer(Modifier.height(14.dp))
                            Text("সবসময় চালু", style = T.label.copy(color = Sub))
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("WhatsApp", on = false); Chip("ফোন কল", on = false); Chip("SMS", on = false)
                            }
                        }
                        3 -> Page(
                            R.drawable.mascot_pray, "৩. ফোন ধরলেই অ্যালার্ট",
                            "পড়ার সময় ফোন তুললে বা নড়লে ভাইব্রেশন ও সাউন্ড বাজবে। সাউন্ড নিজের পছন্দমতো বাছতে পারবে।"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("রিংটোন"); Chip("আপলোড"); Chip("রেকর্ড")
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("সংবেদনশীলতা স্লাইডারে ঠিক করা যায়", style = T.sub, textAlign = TextAlign.Center)
                        }
                        4 -> Page(
                            R.drawable.mascot_smug, "৪. শেখা ও কোটা",
                            "প্রশ্ন বানিয়ে বারবার অনুশীলন করো। সোশ্যাল অ্যাপের কোটা শেষ হলে একটা প্রশ্নের সঠিক উত্তর দিলে আবার সময় পাবে।"
                        ) {
                            SbCard {
                                Text("শেখা ট্যাবে", style = T.title)
                                Text("প্রশ্ন · অনুশীলন · ড্যাশবোর্ড। হোম স্ক্রিনে উইজেটও যোগ করা যায়।", style = T.sub)
                            }
                        }
                        else -> Page(
                            R.drawable.mascot_stern, "৫. শেষ ধাপ: অনুমতি",
                            "অ্যাপ ব্লক আর মাসকট পপ-আপের জন্য নিচের অনুমতিগুলো দিয়ে এসো।"
                        ) {
                            SbCard {
                                PermRow("অ্যাপ ব্লক (Accessibility)", vm.a11y) { Perms.openAccessibility(ctx) }
                                PermRow("অন্য অ্যাপের ওপর মাসকট", vm.overlay) { Perms.openOverlay(ctx) }
                                if (Build.VERSION.SDK_INT >= 33) {
                                    PermRow("নোটিফিকেশন", vm.notif) { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                }
                            }
                            if (!vm.a11y) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Accessibility অন করা না গেলে: App info → ⋮ → \"Allow restricted settings\", তারপর আবার চেষ্টা করো।",
                                    style = T.sub, textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                SbButton("App info খোলো", filled = false) { Perms.openAppInfo(ctx) }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(PAGES) { i ->
                    val w by animateDpAsState(
                        if (i == pager.currentPage) 26.dp else 8.dp,
                        spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "dot"
                    )
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .width(w)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (i == pager.currentPage) Orange else Line)
                    )
                }
            }
            Box(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 20.dp)) {
                SbButton(if (last) "শুরু করি 🚀" else "পরের ধাপ") {
                    if (last) vm.finishOnboarding()
                    else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            }
        }
    }
}

@Composable
private fun Page(res: Int, title: String, text: String, extra: @Composable () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Mascot(res, 210.dp)
    Spacer(Modifier.height(22.dp))
    Text(title, style = T.display.copy(fontSize = 28.sp, lineHeight = 38.sp), textAlign = TextAlign.Center)
    Spacer(Modifier.height(10.dp))
    Text(text, style = T.body.copy(color = Sub), textAlign = TextAlign.Center)
    Spacer(Modifier.height(22.dp))
    extra()
}

@Composable
fun Chip(text: String, on: Boolean = true) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) OrangeSoft else Color(0xFFE4F4E6))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            style = T.label.copy(fontSize = 13.sp, color = if (on) Orange else Color(0xFF2E7D32))
        )
    }
}
