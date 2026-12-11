package com.qirshak.app.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.BuildConfig
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.QirshakLogoImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    prefs: UserPreferences,
    onOpenPrivacy: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onBack: () -> Unit,
) {
    val versionLabel = NumberFormatter.toDisplayDigits(BuildConfig.VERSION_NAME, prefs.useArabicDigits)
    val context = LocalContext.current
    val openLink: (String) -> Unit = { link ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) }
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_about)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            QirshakLogoImage(
                                appIcon = prefs.appIcon,
                                size = 48.dp,
                                cornerRadius = 14.dp,
                                contentDescription = stringResource(R.string.app_name),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "قرشك (Qirshak)",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "الإصدار $versionLabel • رفيقك الشخصي لإدارة المصاريف والميزانيات والأقساط وأهداف التوفير وأسعار الذهب بالكامل على جهازك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FontDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("الخط والتراخيص المفتوحة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "يستخدم التطبيق خط Noto Kufi Arabic من Google Fonts المرخص بموجب رخصة SIL Open Font License 1.1 (OFL.txt المرفق مع التطبيق).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("الشفافية والأذونات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "جميع عمليات التحليل المالي والرسائل والإشعارات والفواتير تتم محليًا على جهازك فقط. الإنترنت يُستخدم فقط لجلب سعر الذهب وأسعار الصرف العامة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        OutlinedButton(
                            onClick = onOpenPrivacy,
                            modifier = Modifier.fillMaxWidth().testTag("about_privacy_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.screen_privacy))
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationAccess,
                            modifier = Modifier.fillMaxWidth().testTag("about_notif_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.screen_notification_access))
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { openLink("mailto:hamzahossam.apps.dev@gmail.com?subject=%D8%B3%D8%A4%D8%A7%D9%84%20%D8%B9%D9%86%20%D9%82%D8%B1%D8%B4%D9%83") },
                            modifier = Modifier.fillMaxWidth().testTag("about_contact_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تواصل معنا")
                        }
                        OutlinedButton(
                            onClick = { openLink("https://github.com/HamzaHossam01/qirshak") },
                            modifier = Modifier.fillMaxWidth().testTag("about_repo_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ريبو المشروع على جيت هاب")
                        }
                        Text(
                            text = "صفحات التواصل بتاعت Hamza Apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { openLink("https://www.instagram.com/hamzahossam01/") },
                                modifier = Modifier.weight(1f).testTag("about_instagram_btn"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_instagram),
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إنستجرام")
                            }
                            OutlinedButton(
                                onClick = { openLink("https://www.facebook.com/people/Hamza-Apps/pfbid02r5aD7h49fB4f7Z2nBTEQUPUnzdx65FfxVYyYCVw2oVtcFmQPwcudJXwXMwALtT1jl/") },
                                modifier = Modifier.weight(1f).testTag("about_facebook_btn"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_facebook),
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فيسبوك")
                            }
                        }
                    }
                }
            }
        }
    }
}
