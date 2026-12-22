package com.broeski.launcher.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.broeski.launcher.ui.LauncherUiState
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    uiState: LauncherUiState,
    isExpandedLayout: Boolean,
    canDismissBack: Boolean,
    onRequestDefaultLauncher: () -> Unit,
    onRefreshDefaultLauncher: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRefreshNotificationListener: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onRefreshUsageAccess: () -> Unit,
    onFinish: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = true) {
        when {
            pagerState.currentPage > 0 -> {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            }
            canDismissBack -> onDismiss()
        }
    }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF5111218),
                Color(0xFA161822),
                Color(0xFC0C0D12),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (isExpandedLayout) 560.dp else 440.dp)
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Broeski Launcher",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.65f),
                )
                TextButton(onClick = onFinish) {
                    Text(
                        text = "Skip",
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isExpandedLayout) 560.dp else 440.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when (page) {
                            0 -> WelcomeStep(
                                onGetStarted = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                },
                            )

                            1 -> DefaultLauncherStep(
                                isEnabled = uiState.isDefaultLauncher,
                                onRefresh = onRefreshDefaultLauncher,
                                onRequestDefaultLauncher = onRequestDefaultLauncher,
                                onNext = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                },
                            )

                            2 -> NotificationAccessStep(
                                isEnabled = uiState.isNotificationListenerEnabled,
                                onRefresh = onRefreshNotificationListener,
                                onOpenSettings = onOpenNotificationListenerSettings,
                                onNext = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(3) }
                                },
                            )

                            3 -> UsageAccessStep(
                                isEnabled = uiState.isUsageAccessGranted,
                                onRefresh = onRefreshUsageAccess,
                                onOpenSettings = onOpenUsageAccessSettings,
                                onFinish = onFinish,
                            )
                        }
                    }
                }
            }

            // Bottom indicator + step counter
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { index ->
                        val isSelected = index == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (isSelected) 22.dp else 7.dp,
                            label = "onboardingDotWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.28f)
                            },
                            label = "onboardingDotColor",
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = width, height = 7.dp)
                                .clip(if (isSelected) RoundedCornerShape(4.dp) else CircleShape)
                                .background(color)
                                .clickable {
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                },
                        )
                    }
                }
                Text(
                    text = "${pagerState.currentPage + 1} of 4",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OnboardingIconHeader(icon = Icons.Rounded.Star)

        Text(
            text = "A calmer home screen.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )

        Text(
            text = "Minimal, foldable-aware, and built to help you use apps intentionally without clutter or distractions.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.76f),
            textAlign = TextAlign.Center,
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WelcomeHighlightRow(
                    icon = Icons.Rounded.Home,
                    title = "Fast & Foldable-Aware",
                    subtitle = "Tailored layouts for Compact and Expanded screens with swipeable widget stacks.",
                )
                WelcomeHighlightRow(
                    icon = Icons.Rounded.Lock,
                    title = "Intentional Friction",
                    subtitle = "Optional Challenge Gates help pause doom-scrolling before opening distracting apps.",
                )
                WelcomeHighlightRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Private by Design",
                    subtitle = "Promo detection and usage badges stay 100% on your device. Every permission is optional.",
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onGetStarted,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Get Started",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun DefaultLauncherStep(
    isEnabled: Boolean,
    onRefresh: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onNext: () -> Unit,
) {
    ObserveOnResume(onResume = onRefresh)

    PermissionOnboardingCard(
        icon = Icons.Rounded.Home,
        tagLabel = "Recommended",
        title = "Set as Default Launcher",
        description = "Make Broeski Launcher your home screen so pressing Home always returns cleanly here without switching back to another launcher.",
        detailNote = "You can change your default home app anytime in Android Settings.",
        isEnabled = isEnabled,
        primaryLabel = if (isEnabled) "Continue" else "Set as Default Launcher",
        onPrimaryClick = if (isEnabled) onNext else onRequestDefaultLauncher,
        secondaryLabel = if (isEnabled) null else "Skip for now",
        onSecondaryClick = onNext,
    )
}

@Composable
private fun NotificationAccessStep(
    isEnabled: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onNext: () -> Unit,
) {
    ObserveOnResume(onResume = onRefresh)

    PermissionOnboardingCard(
        icon = Icons.Rounded.Notifications,
        tagLabel = "Optional",
        title = "Notification Access",
        description = "Enable 100% on-device promo detection to spot noisy shopping and marketing channels and offer one-tap mute suggestions on Page 0.",
        detailNote = "Messages, calls, alarms, and navigation are never flagged. Nothing ever leaves your device.",
        isEnabled = isEnabled,
        primaryLabel = if (isEnabled) "Continue" else "Enable Notification Access",
        onPrimaryClick = if (isEnabled) onNext else onOpenSettings,
        secondaryLabel = if (isEnabled) null else "Not now",
        onSecondaryClick = onNext,
    )
}

@Composable
private fun UsageAccessStep(
    isEnabled: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onFinish: () -> Unit,
) {
    ObserveOnResume(onResume = onRefresh)

    PermissionOnboardingCard(
        icon = Icons.Rounded.DateRange,
        tagLabel = "Optional",
        title = "Usage Access",
        description = "Allow Broeski Launcher to query today's foreground time so restricted apps display subtle daily screen-time pill badges (like \"14m\") on Home and the App List.",
        detailNote = "Only queried locally when granted, and only shown on apps you mark as restricted.",
        isEnabled = isEnabled,
        primaryLabel = if (isEnabled) "Finish Setup" else "Grant Usage Access",
        onPrimaryClick = if (isEnabled) onFinish else onOpenSettings,
        secondaryLabel = if (isEnabled) null else "Finish Setup",
        onSecondaryClick = onFinish,
    )
}

@Composable
private fun PermissionOnboardingCard(
    icon: ImageVector,
    tagLabel: String,
    title: String,
    description: String,
    detailNote: String,
    isEnabled: Boolean,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String?,
    onSecondaryClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OnboardingIconHeader(icon = icon)

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
            ) {
                Text(
                    text = tagLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            AnimatedVisibility(
                visible = isEnabled,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF1F3B2C),
                    border = BorderStroke(1.dp, Color(0xFF66D19E).copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Enabled",
                            tint = Color(0xFF66D19E),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Enabled",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA7F3D0),
                        )
                    }
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Start,
                )
                Text(
                    text = detailNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.60f),
                    textAlign = TextAlign.Start,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onPrimaryClick,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelLarge,
            )
        }

        if (secondaryLabel != null) {
            TextButton(
                onClick = onSecondaryClick,
                modifier = Modifier.height(44.dp),
            ) {
                Text(
                    text = secondaryLabel,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        } else {
            Spacer(modifier = Modifier.height(44.dp))
        }
    }
}

@Composable
private fun OnboardingIconHeader(icon: ImageVector) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)),
        modifier = Modifier.size(64.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.68f),
            )
        }
    }
}

@Composable
private fun ObserveOnResume(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnResume by rememberUpdatedState(onResume)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
