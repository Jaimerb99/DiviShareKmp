package com.jrb.divishare.presentation.screens.home.tabs

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.component.HeaderCard
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
fun CalculatorScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        HeaderCard(
            title = "Currency exchange",
            icon = Res.drawable.ic_cash,
            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            contentColor = Color.White
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Amount",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(Res.drawable.ic_logo), null, Modifier.size(36.dp))
                    Text("USD", Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold, color = Color.White)
                    Image(painterResource(Res.drawable.ic_arrow), null, colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.size(16.dp))

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                        Text("1000.00", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color(0xFF1E1E1E))
                    }
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    HorizontalDivider(color = Color.White, thickness = 2.dp)
                    Image(
                        painter = painterResource(Res.drawable.ic_interchange),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = "Converted Amount",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(Res.drawable.ic_logo), null, Modifier.size(36.dp))
                    Text("SGD", Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold, color = Color.White)
                    Image(painterResource(Res.drawable.ic_arrow), null, colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.size(16.dp))

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                        Text("1356.74", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color(0xFF1E1E1E))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Indicative Exchange Rate", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        Text("1 USD = 1.36 SGD", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}