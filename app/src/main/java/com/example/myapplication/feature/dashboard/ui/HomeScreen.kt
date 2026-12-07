package com.example.myapplication.feature.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import kotlinx.coroutines.delay

private data class HeroSlide(
    val title: String,
    val tag: String,
    val desc: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    user: UserResponse,
    contentPadding: PaddingValues
) {
    val slides = remember {
        listOf(
            HeroSlide(
                "Fasilitas Produksi Modern",
                "Smart Manufacturing",
                "Teknologi manufaktur terdepan dengan standar kualitas internasional untuk menghasilkan produk berkualitas tinggi.",
                Color(0xFF1E3A8A), Color(0xFF0F172A), Icons.Default.Factory
            ),
            HeroSlide(
                "Tim Maintenance Profesional",
                "24/7 Technical Support",
                "Tim teknisi berpengalaman yang siap melakukan perawatan dan perbaikan mesin dengan respons cepat 24/7.",
                Color(0xFF0F766E), Color(0xFF0F172A), Icons.Default.Engineering
            ),
            HeroSlide(
                "Quality Control",
                "Zero-Defect Standard",
                "Sistem kontrol kualitas yang ketat untuk memastikan setiap produk memenuhi standar kualitas terbaik.",
                Color(0xFF3730A3), Color(0xFF111827), Icons.Default.VerifiedUser
            ),
            HeroSlide(
                "Smart Factory Technology",
                "Industry 4.0",
                "Implementasi teknologi Industry 4.0 dengan sistem monitoring dan reporting otomatis untuk efisiensi maksimal.",
                Color(0xFF1D4ED8), Color(0xFF1E293B), Icons.Default.Memory
            )
        )
    }

    var activeSlide by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(4500L)
            activeSlide = (activeSlide + 1) % slides.size
        }
    }

    val current = slides[activeSlide]
    val ext = LocalExtendedColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader(
            title = "Selamat datang, ${user.name.substringBefore(" ")}",
            subtitle = buildString {
                append(UserRoles.displayLabel(user.role))
                if (!user.departmentName.isNullOrBlank()) append(" · ${user.departmentName}")
                if (!user.lineName.isNullOrBlank()) append(" · ${user.lineName}")
            }
        ) {
            AppTag(text = UserRoles.displayLabel(user.role), primary = true)
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ext.borderColor),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(current.startColor, current.endColor)))
            ) {
                Icon(
                    imageVector = current.icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 20.dp, y = (-10).dp)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, end = 18.dp, bottom = 36.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = current.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = current.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = current.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = { activeSlide = (activeSlide - 1 + slides.size) % slides.size },
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp).size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Sebelumnya", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = { activeSlide = (activeSlide + 1) % slides.size },
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Selanjutnya", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val isSelected = idx == activeSlide
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (isSelected) 18.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.45f))
                                .clickable { activeSlide = idx }
                        )
                    }
                }
            }
        }

        val infoCards = listOf(
            Triple(Icons.Default.PrecisionManufacturing, "Sistem Pelaporan", "Laporkan kerusakan mesin dengan mudah dan cepat melalui sistem digital terintegrasi."),
            Triple(Icons.Default.Schedule, "Respons Cepat", "Tim maintenance siap memberikan respons perbaikan terstruktur sesuai jadwal."),
            Triple(Icons.Default.ShowChart, "Monitoring Real-time", "Pantau status perbaikan, MTTR, dan jadwal maintenance secara real-time.")
        )
        infoCards.forEach { (icon, title, desc) ->
            SectionCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIconBox(icon = icon, tone = Tone.Primary, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}