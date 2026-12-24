package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Bathtub
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Iron
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Toys
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.Window
import androidx.compose.ui.graphics.vector.ImageVector

fun mapEquilibraIcon(iconName: String): ImageVector = when (iconName) {
    "restaurant" -> Icons.Outlined.Restaurant
    "cleaning" -> Icons.Outlined.CleaningServices
    "kitchen" -> Icons.Outlined.Kitchen
    "bathtub" -> Icons.Outlined.Bathtub
    "home" -> Icons.Outlined.Home
    "auto_awesome", "sparkles" -> Icons.Outlined.AutoAwesome
    "window" -> Icons.Outlined.Window
    "local_laundry" -> Icons.Outlined.LocalLaundryService
    "checkroom" -> Icons.Outlined.Checkroom
    "iron" -> Icons.Outlined.Iron
    "bed" -> Icons.Outlined.Bed
    "shopping_cart" -> Icons.Outlined.ShoppingCart
    "delete" -> Icons.Outlined.DeleteOutline
    "receipt" -> Icons.Outlined.ReceiptLong
    "psychology" -> Icons.Outlined.Psychology
    "calendar" -> Icons.Outlined.CalendarMonth
    "checklist" -> Icons.Outlined.Checklist
    "directions_walk" -> Icons.AutoMirrored.Outlined.DirectionsWalk
    "family" -> Icons.Outlined.FamilyRestroom
    "pets" -> Icons.Outlined.Pets
    "build" -> Icons.Outlined.Build
    "eco" -> Icons.Outlined.Eco
    "fitness" -> Icons.Outlined.FitnessCenter
    "healing" -> Icons.Outlined.Healing
    "self_improvement" -> Icons.Outlined.SelfImprovement
    "medical" -> Icons.Outlined.MedicalServices
    "book" -> Icons.AutoMirrored.Outlined.MenuBook
    "wb_sunny" -> Icons.Outlined.WbSunny
    "coffee" -> Icons.Outlined.Coffee
    "beach_access" -> Icons.Outlined.BeachAccess
    "weekend" -> Icons.Outlined.Weekend
    "flight" -> Icons.Outlined.Flight
    "spa" -> Icons.Outlined.Spa
    "bakery" -> Icons.Outlined.BakeryDining
    "movie" -> Icons.Outlined.Movie
    "toys" -> Icons.Outlined.Toys
    "school" -> Icons.Outlined.School
    "star" -> Icons.Outlined.Star
    "gift" -> Icons.Outlined.CardGiftcard
    else -> Icons.Outlined.TaskAlt
}
