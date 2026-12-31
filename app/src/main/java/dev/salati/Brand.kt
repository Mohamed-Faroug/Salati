package dev.salati

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.net.toUri

@Composable
fun BrandPanel(tint: Color, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(tint)) {
        Canvas(Modifier.matchParentSize()) {
            val center =
                Offset(
                    if (layoutDirection == LayoutDirection.Rtl) size.width * .14f
                    else size.width * .86f,
                    size.height * .58f,
                )
            repeat(4) { i ->
                drawCircle(
                    Cream.copy(alpha = if (tint == Forest) .12f else .48f),
                    (48 + 17 * i).dp.toPx(),
                    center,
                    style = Stroke(1.dp.toPx()),
                )
            }
        }
        CompositionLocalProvider(LocalContentColor provides if (tint == Forest) Cream else Forest) {
            Column(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

@Composable
fun Mascot(size: Dp) {
    Image(painterResource(R.drawable.mascot), null, Modifier.size(size).scale(1.20f))
}

@Composable
fun PageTitle(title: String, icon: ImageVector, tint: Color) {
    Line(Modifier.padding(vertical = 5.dp)) {
        Heading(title, Modifier.weight(1f).semantics { heading() }, 32)
        Box(
            Modifier.size(46.dp).background(tint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (tint == Lilac) Ink else Forest)
        }
    }
}

@Composable private fun developerName() = tr("Mohamed Faroug", "محمد فاروق")

@Composable private fun aboutTitle() = tr("About the developer", "عن المطوّر")

@Composable
fun MakerLink(open: () -> Unit) {
    Line(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(Lilac)
            .clickable(onClick = open)
            .padding(15.dp)
    ) {
        Image(painterResource(R.drawable.mohamed), null, Modifier.size(52.dp).clip(CircleShape))
        Column(Modifier.weight(1f)) {
            Caption(aboutTitle(), color = Ink)
            Heading(developerName(), size = 19, color = Ink)
        }
        Icon(if (ar) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight, null, tint = Ink)
    }
}

private const val whatsapp = "https://wa.me/966548239346"

private data class Contact(val label: String, val icon: ImageVector, val link: String)

@Composable
private fun ContactRow(contact: Contact) {
    val ctx = LocalContext.current
    val error = tr("Couldn’t open link", "تعذّر فتح الرابط")
    Line(
        Modifier.clip(RoundedCornerShape(12.dp))
            .clickable {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, (contact.link).toUri()))
                } catch (_: android.content.ActivityNotFoundException) {
                    Toast.makeText(ctx, error, Toast.LENGTH_SHORT).show()
                }
            }
            .heightIn(min = 52.dp)
            .padding(horizontal = 4.dp)
    ) {
        Icon(contact.icon, null, tint = colors.primary)
        Text(contact.label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            null,
            Modifier.size(18.dp),
            colors.onSurfaceVariant,
        )
    }
}

@Composable
fun Maker(back: () -> Unit) {
    val profiles =
        listOf(
            Contact(tr("WhatsApp", "واتساب"), Icons.AutoMirrored.Rounded.Chat, whatsapp),
            Contact("GitHub", Icons.Rounded.Code, "https://github.com/Mohamed-Faroug"),
            Contact(
                tr("LinkedIn", "لينكدإن"),
                Icons.Rounded.WorkOutline,
                "https://www.linkedin.com/in/mohamed-faroug/",
            ),
            Contact(
                tr("YouTube", "يوتيوب"),
                Icons.Rounded.PlayCircleOutline,
                "https://www.youtube.com/@Mohamed-Faroug",
            ),
            Contact(
                tr("X (Twitter)", "إكس (تويتر)"),
                Icons.Rounded.AlternateEmail,
                "https://twitter.com/MohamedFroug",
            ),
            Contact(
                tr("Facebook", "فيسبوك"),
                Icons.Rounded.Public,
                "https://www.facebook.com/Mohamed.Froug",
            ),
        )
    Page {
        Line {
            IconButton(onClick = back) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "رجوع"))
            }
            Heading(aboutTitle(), size = 25)
        }
        BrandPanel(Forest) {
            Image(
                painterResource(R.drawable.mohamed),
                developerName(),
                Modifier.align(Alignment.CenterHorizontally)
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(2.dp, Sage, CircleShape),
            )
            Heading(developerName(), Modifier.align(Alignment.CenterHorizontally), 28)
            Text(
                tr(
                    "Software Developer & IT Infrastructure Engineer",
                    "مطوّر برمجيات ومهندس بنية تحتية لتقنية المعلومات",
                ),
                Modifier.fillMaxWidth(),
                color = Mint,
                textAlign = TextAlign.Center,
            )
        }
        Panel {
            Line {
                Mascot(48.dp)
                Column(Modifier.weight(1f)) {
                    Heading(tr("Salati", "صلاتي") + "  ·  " + BuildConfig.VERSION_NAME)
                    Caption(
                        tr(
                            "An offline prayer journal. Your records stay on your device unless you export them.",
                            "سجلّ صلاة يعمل دون إنترنت. تبقى سجلاتك على جهازك ما لم تصدّرها.",
                        )
                    )
                }
            }
            val draft =
                tr(
                    "Hi Mohamed, I have feedback about Salati ",
                    "مرحبًا محمد، لدي ملاحظة حول صلاتي ",
                ) + BuildConfig.VERSION_NAME
            ContactRow(
                Contact(
                    tr("Send feedback via WhatsApp", "إرسال ملاحظات عبر واتساب"),
                    Icons.Rounded.Forum,
                    whatsapp + "?text=" + Uri.encode(draft),
                )
            )
        }
        Heading(tr("Find me online", "حساباتي"))
        Panel {
            profiles.forEachIndexed { index, contact ->
                if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                ContactRow(contact)
            }
        }
        Panel {
            Heading(tr("More of my work", "من أعمالي"))
            Caption(
                tr(
                    "Farz helps you review and organize photos and videos.",
                    "يساعدك فرز على مراجعة الصور والفيديوهات وتنظيمها.",
                )
            )
            ContactRow(
                Contact(
                    tr("Farz on GitHub", "مشروع فرز على GitHub"),
                    Icons.Rounded.Collections,
                    "https://github.com/Mohamed-Faroug/Farz",
                )
            )
        }
    }
}
