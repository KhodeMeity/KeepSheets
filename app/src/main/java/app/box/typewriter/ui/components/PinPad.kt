package app.box.typewriter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.box.typewriter.ui.theme.LocalBoxColors

const val PIN_LENGTH = 4

/** A 4-digit PIN pad. [onComplete] is called with the digits and the pad clears itself. */
@Composable
fun PinPad(
    title: String,
    subtitle: String? = null,
    error: Boolean = false,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalBoxColors.current
    val chrome = LocalChromeFont.current
    var pin by remember { mutableStateOf("") }

    fun press(d: String) {
        if (pin.length >= PIN_LENGTH) return
        val next = pin + d
        if (next.length == PIN_LENGTH) {
            pin = ""
            onComplete(next)
        } else {
            pin = next
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontFamily = chrome, fontSize = 18.sp, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            if (error) "Wrong PIN, try again" else (subtitle ?: " "),
            fontSize = 13.sp, color = if (error) c.ledRed else c.ink.copy(alpha = 0.5f),
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (i in 0 until PIN_LENGTH) {
                val filled = i < pin.length
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) c.accent else androidx.compose.ui.graphics.Color.Transparent)
                        .border(1.5.dp, if (filled) c.accent else c.ink.copy(alpha = 0.35f), CircleShape),
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<"))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (r in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    for (k in r) {
                        if (k.isEmpty()) {
                            Spacer(Modifier.size(64.dp))
                        } else {
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(c.keyFace)
                                    .border(1.dp, c.outline, CircleShape)
                                    .clickable {
                                        if (k == "<") pin = pin.dropLast(1) else press(k)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (k == "<") {
                                    BoxIconImage(BoxIcon.ArrowLeft, c.ink, size = 22.dp)
                                } else {
                                    Text(k, fontFamily = chrome, fontSize = 24.sp, color = c.ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
