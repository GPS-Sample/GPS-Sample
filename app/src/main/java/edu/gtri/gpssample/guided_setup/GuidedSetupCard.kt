package edu.gtri.gpssample.guided_setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CardBackground = Color(0xFF263445)
private val AccentBlue = Color(0xFF3986D7)

@Composable
fun GuidedSetupCard(
    title: String,
    description: String,
    progress: String,
    nextEnabled: Boolean = true,
    showSkipButton: Boolean = true,
    showPrevButton: Boolean = true,
    showNextButton: Boolean = true,
    onNext: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .background(
                color = CardBackground,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = progress,
            color = Color(0xFF9DB9D5),
            fontSize = 12.sp
        )

        Text(
            text = title,
            color = Color.White,
            fontSize = 19.sp
        )

        Text(
            text = description,
            color = Color(0xFFE3E9EF),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showSkipButton)
            {
                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text("Cancel")
                }
            }

            if (onPrevious != null && showPrevButton) {
                OutlinedButton(
                    onClick = onPrevious,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text("Previous")
                }
            }

            if (showNextButton)
            {
                Button(
                    onClick = onNext,
                    enabled = nextEnabled,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentBlue
                    )
                ) {
                    Text("Next")
                }
            }
        }
    }
}