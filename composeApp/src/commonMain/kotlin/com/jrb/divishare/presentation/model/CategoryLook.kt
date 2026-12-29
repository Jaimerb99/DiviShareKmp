package com.jrb.divishare.presentation.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.RepeatPeriod
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.category_bills
import divishare.composeapp.generated.resources.category_food
import divishare.composeapp.generated.resources.category_general
import divishare.composeapp.generated.resources.category_gifts
import divishare.composeapp.generated.resources.category_groceries
import divishare.composeapp.generated.resources.category_health
import divishare.composeapp.generated.resources.category_home
import divishare.composeapp.generated.resources.category_leisure
import divishare.composeapp.generated.resources.category_shopping
import divishare.composeapp.generated.resources.category_transport
import divishare.composeapp.generated.resources.category_travel
import divishare.composeapp.generated.resources.repeat_monthly
import divishare.composeapp.generated.resources.repeat_weekly
import divishare.composeapp.generated.resources.repeat_yearly
import org.jetbrains.compose.resources.StringResource

val ExpenseCategory.label: StringResource
    get() = when (this) {
        ExpenseCategory.GENERAL -> Res.string.category_general
        ExpenseCategory.FOOD -> Res.string.category_food
        ExpenseCategory.GROCERIES -> Res.string.category_groceries
        ExpenseCategory.TRANSPORT -> Res.string.category_transport
        ExpenseCategory.HOME -> Res.string.category_home
        ExpenseCategory.BILLS -> Res.string.category_bills
        ExpenseCategory.LEISURE -> Res.string.category_leisure
        ExpenseCategory.TRAVEL -> Res.string.category_travel
        ExpenseCategory.SHOPPING -> Res.string.category_shopping
        ExpenseCategory.HEALTH -> Res.string.category_health
        ExpenseCategory.GIFTS -> Res.string.category_gifts
    }

val ExpenseCategory.icon: ImageVector
    get() = when (this) {
        ExpenseCategory.GENERAL -> Icons.AutoMirrored.Filled.ReceiptLong
        ExpenseCategory.FOOD -> Icons.Default.Restaurant
        ExpenseCategory.GROCERIES -> Icons.Default.ShoppingCart
        ExpenseCategory.TRANSPORT -> Icons.Default.DirectionsCar
        ExpenseCategory.HOME -> Icons.Default.Home
        ExpenseCategory.BILLS -> Icons.Default.Bolt
        ExpenseCategory.LEISURE -> Icons.Default.LocalActivity
        ExpenseCategory.TRAVEL -> Icons.Default.Luggage
        ExpenseCategory.SHOPPING -> Icons.Default.Checkroom
        ExpenseCategory.HEALTH -> Icons.Default.LocalHospital
        ExpenseCategory.GIFTS -> Icons.Default.CardGiftcard
    }

val RepeatPeriod.label: StringResource
    get() = when (this) {
        RepeatPeriod.WEEKLY -> Res.string.repeat_weekly
        RepeatPeriod.MONTHLY -> Res.string.repeat_monthly
        RepeatPeriod.YEARLY -> Res.string.repeat_yearly
    }
