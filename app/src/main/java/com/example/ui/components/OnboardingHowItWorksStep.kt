package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

@Composable
internal fun OnboardingHowItWorksStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("onboarding_how_it_works_step"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Card
        OpalGlassSurface(
            elevated = true,
            highlighted = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "GUIDE • FEATURES & UNLOCK RULES",
                    color = AccentTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "How Flowstate Works",
                    color = MonoPureWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "A quick guide to every shield, focus tool, reward, and how to pause or turn them off.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )
            }
        }

        HowItWorksCard(
            icon = Icons.Default.Shield,
            accent = AccentTeal,
            accentBg = AccentTealSoft,
            badge = "APP SHIELD",
            title = "Blocked Apps & Day Passes",
            body = "Pick distracting apps to pause behind a calm breathing shield and daily limit. Need a quick look? Spend a Day Pass after a short math check (1–3 questions). Not a student? Turn math checks off in Settings with a 3-step confirmation."
        )

        HowItWorksCard(
            icon = Icons.Default.PlayCircleOutline,
            accent = AccentAmber,
            accentBg = AccentAmberSoft,
            badge = "YOUTUBE SHORTS",
            title = "Shorts Shield & Scroll Passes",
            body = "Blocks YouTube Shorts only while regular YouTube stays open. Choose in Step 4 whether to keep the Scroll Gate ON or OFF (starts ON by default). Unlock Shorts with 6 daily Scroll Passes (1–20 min, offline math check; no breathing timer). If you use a Day Pass on YouTube, Shorts auto-backs out to regular video."
        )

        HowItWorksCard(
            icon = Icons.Default.School,
            accent = OpalViolet,
            accentBg = OpalGlassCardElevated,
            badge = "DISABLING SHIELDS",
            title = "Turning a Shield Off",
            body = "To turn an app shield or YouTube Shorts Shield completely OFF, solve a Class 10 math problem and upload a photo of your steps (+20 bonus points). App shields also offer Emergency Override (5/day, hold 3s). Shorts Shield has no Emergency Override — tap Cancel or use a Scroll Pass."
        )

        HowItWorksCard(
            icon = Icons.Default.Timer,
            accent = AccentTeal,
            accentBg = AccentTealSoft,
            badge = "DEEP FOCUS",
            title = "Focus Timer & Lockdown Mode",
            body = "Run timed focus sessions or full Lockdown Mode to block distractions. Incoming phone calls and WhatsApp messages can unlock Lockdown automatically if you grant those permissions."
        )

        HowItWorksCard(
            icon = Icons.Default.AutoAwesome,
            accent = OpalViolet,
            accentBg = OpalGlassCardElevated,
            badge = "REWARDS",
            title = "18 Focus Gems & Asteroid Captures",
            body = "Earn focus points from sessions, resisted temptations, and solved math checks to evolve 18 gemstones and capture rare asteroids."
        )

        HowItWorksCard(
            icon = Icons.Default.Cake,
            accent = AccentAmber,
            accentBg = AccentAmberSoft,
            badge = "BIRTHDAY",
            title = "Annual +1,000 Birthday Bonus",
            body = "Save your birthday once (optional) to get a yearly birthday wish and +1,000 bonus points kept separate from Focus Gems."
        )

        HowItWorksCard(
            icon = Icons.Default.Watch,
            accent = AccentTeal,
            accentBg = AccentTealSoft,
            badge = "EXTRAS",
            title = "Widgets, Wear OS & Cloud Backup",
            body = "Add home screen widgets, pair a Fossil Gen 6 watch over Wi-Fi, and connect Google Sign-In anytime for optional cloud backup. Everything stays local-first by default."
        )
    }
}

@Composable
private fun HowItWorksCard(
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    badge: String,
    title: String,
    body: String
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentBg)
                    .border(0.65.dp, OpalSpecularBorderBrush, RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = accentBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badge,
                        color = accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = MonoPureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = body,
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}
