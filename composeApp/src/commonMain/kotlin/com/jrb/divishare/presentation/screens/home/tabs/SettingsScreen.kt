package com.jrb.divishare.presentation.screens.home.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.component.HeaderCard
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {

        HeaderCard(
            title = "Settings",
            icon = Res.drawable.ic_settings,
            backgroundColor = Color(0xFFE7EAEE),
            contentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Contenedor Gris de Ajustes
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            color = Color(0xFFE7EAEE)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Fila Moneda con ic_cash
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(Res.drawable.ic_cash), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Text("Currency", modifier = Modifier.padding(start = 12.dp))
                    Spacer(modifier = Modifier.weight(1f))
                    // Selector blanco de moneda
                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("€ (Eur)", fontWeight = FontWeight.Bold)
                            Icon(painterResource(Res.drawable.ic_arrow), null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Fila Biometría con ic_fingerprint
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(Res.drawable.ic_fingerprint), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Text("Biometrics", modifier = Modifier.padding(start = 12.dp))
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = true,
                        onCheckedChange = {},
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            checkedThumbColor = Color.White
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))


        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(Res.drawable.ic_version), null, modifier = Modifier.size(18.dp), tint = Color.Gray)
            Text(" Divishare version 1.0", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}