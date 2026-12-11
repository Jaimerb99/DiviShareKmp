package com.jrb.divishare.utils

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.tooling.preview.Preview

@Preview(showBackground = true, widthDp = 600, heightDp = 1400)
@Composable
fun FullResourceLibraryPreview() {
    DiviShareTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(16.dp)
        ) {
            Text(
                text = "Catálogo Completo de Recursos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp),
                color = MaterialTheme.colorScheme.primary
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(5), // 3 columnas para que se vean más grandes
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                val allResources = listOf(
                    // --- UI e Iconos de Sistema ---
                    "Add Contact" to Res.drawable.ic_add_contact,
                    "Add Project" to Res.drawable.ic_add_project,
                    "Arrow" to Res.drawable.ic_arrow,
                    "Balance Split" to Res.drawable.ic_balance_split,
                    "Calculator" to Res.drawable.ic_calculator,
                    "Camera" to Res.drawable.ic_camera_sheet,
                    "Cancel" to Res.drawable.ic_cancel,
                    "Cash" to Res.drawable.ic_cash,
                    "Checked" to Res.drawable.ic_checkbox_checked,
                    "Unchecked" to Res.drawable.ic_checkbox_unchecked,
                    "Closed Eye" to Res.drawable.ic_closed_eye,
                    "Contacts" to Res.drawable.ic_contacts,
                    "Delete" to Res.drawable.ic_delete,
                    "Fingerprint" to Res.drawable.ic_fingerprint,
                    "Home" to Res.drawable.ic_home,
                    "Interchange" to Res.drawable.ic_interchange,
                    "Logo" to Res.drawable.ic_logo,
                    "Accept" to Res.drawable.ic_ok_accept,
                    "Open Eye" to Res.drawable.ic_open_eye,
                    "Settings" to Res.drawable.ic_settings,
                    "Settings Gear" to Res.drawable.ic_settings_gear,
                    "Users" to Res.drawable.ic_users,
                    "Version" to Res.drawable.ic_version,

                    // --- Iconos de Proyectos (Categorías) ---
                    "Airplane" to Res.drawable.ic_project_airplane,
                    "Bag" to Res.drawable.ic_project_bag,
                    "Bandaids" to Res.drawable.ic_project_bandaids,
                    "Banner" to Res.drawable.ic_project_banner,
                    "Beer" to Res.drawable.ic_project_beer,
                    "Cake" to Res.drawable.ic_project_cake,
                    "Car" to Res.drawable.ic_project_car,
                    "Cloud" to Res.drawable.ic_project_cloud,
                    "Cocktail" to Res.drawable.ic_project_cocktail,
                    "Coconut" to Res.drawable.ic_project_coconut_tree,
                    "Confetti" to Res.drawable.ic_project_confetti,
                    "Cross" to Res.drawable.ic_project_cross,
                    "Gift" to Res.drawable.ic_project_gift,
                    "Ice Cube" to Res.drawable.ic_project_ice_cube,
                    "Luggage" to Res.drawable.ic_project_luggage,
                    "Papers" to Res.drawable.ic_project_papers,
                    "Pie" to Res.drawable.ic_project_pie,
                    "Pills" to Res.drawable.ic_project_pills,
                    "Pizza" to Res.drawable.ic_project_pizza,
                    "Sun" to Res.drawable.ic_project_sun,
                    "Sunglasses" to Res.drawable.ic_project_sunglasses,
                    "Syringe" to Res.drawable.ic_project_syringe,
                    "Two People" to Res.drawable.ic_project_two_people,
                    "Water Drop" to Res.drawable.ic_project_water_drop,

                    // --- Ilustraciones y Onboarding ---
                    "Inbox" to Res.drawable.illustration_inbox,
                    "No Results" to Res.drawable.illustration_no_results,
                    "Login" to Res.drawable.illustration_login,
                    "Finances" to Res.drawable.illustration_finances,
                    "Windows" to Res.drawable.illustration_windows,
                    "Puzzle" to Res.drawable.illustration_puzzle,
                    "Globe" to Res.drawable.illustration_globe,
                    "Security" to Res.drawable.illustration_security,
                    "Friends" to Res.drawable.illustration_friends,
                    "Empty List" to Res.drawable.illustration_empty_list,
                    "Nobody Home" to Res.drawable.illustration_nobody_home,
                    "Search" to Res.drawable.illustration_search,
                    "Not Found" to Res.drawable.illustration_not_found,
                    "Deleted" to Res.drawable.illustration_deleted,
                    "Call Service" to Res.drawable.illustration_call_service
                )

                items(allResources) { (name, res) ->
                    ResourceDisplayCard(name, res)
                }
            }
        }
    }
}

@Composable
private fun ResourceDisplayCard(name: String, res: DrawableResource) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF1F3F4), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier.size(60.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(res),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            fontSize = 10.sp,
            color = Color(0xFF5F6368),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}