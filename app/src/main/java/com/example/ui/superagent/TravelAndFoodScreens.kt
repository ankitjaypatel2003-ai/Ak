package com.example.ui.superagent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassGlyph
import com.example.ui.components.LiquidGlassIcon
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassTone
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

@Composable
fun TravelBookingScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean
) {
    var fromStation by remember { mutableStateOf("") }
    var toStation by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("") }
    var pnr by remember { mutableStateOf("") }
    var passengerNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassIcon(LiquidGlassGlyph.SECURITY, null, size = 24.dp, tone = LiquidGlassTone.EMERALD)
                Text(
                    text = if (isHindi) {
                        "सुरक्षित मोड: JARVIS कभी पासवर्ड/OTP नहीं मांगता और बिना पुष्टि पेमेंट नहीं करता। बुकिंग आधिकारिक IRCTC / ConfirmTkt / Ixigo पोर्टल पर खुलेगी।"
                    } else {
                        "Official Portal Mode: Direct seat/fare booking APIs require authorized IRCTC partner access. JARVIS prepares your details & opens official IRCTC / ConfirmTkt / Ixigo only after your confirmation."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fromStation,
                        onValueChange = { fromStation = it },
                        label = { Text(if (isHindi) "कहाँ से" else "From") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                        modifier = Modifier.weight(1f).testTag("travel_from_input")
                    )
                    OutlinedTextField(
                        value = toStation,
                        onValueChange = { toStation = it },
                        label = { Text(if (isHindi) "कहाँ तक" else "To") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                        modifier = Modifier.weight(1f).testTag("travel_to_input")
                    )
                }
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text(if (isHindi) "यात्रा तारीख (उदा. 25 Dec)" else "Journey Date (e.g., 25 Dec)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passengerNotes,
                    onValueChange = { passengerNotes = it },
                    label = { Text(if (isHindi) "यात्री नोट्स (पासवर्ड/OTP न लिखें)" else "Passenger Draft (no passwords/OTPs)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            superVm.requestConfirmation(
                                PendingConfirmationAction(
                                    title = if (isHindi) "ट्रेन खोज खोलें?" else "Open Official Train Search?",
                                    summary = "${fromStation.ifBlank { "Station" }} → ${toStation.ifBlank { "Destination" }} ($dateLabel). Final booking & payment always happen on official portal.",
                                    confirmLabel = if (isHindi) "पोर्टल खोलें" else "Open Portal",
                                    onConfirm = {
                                        superVm.saveTravelDraft(fromStation, toStation, dateLabel, "", passengerNotes)
                                        superVm.intents.searchIrctcTrains(fromStation, toStation, dateLabel)
                                    }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("travel_search_button")
                    ) { Text(if (isHindi) "ट्रेन खोजें" else "Search Trains", maxLines = 1) }

                    OutlinedButton(
                        onClick = { superVm.saveTravelDraft(fromStation, toStation, dateLabel, pnr, passengerNotes) },
                        border = BorderStroke(1.dp, ListeningEmerald),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(if (isHindi) "ड्राफ़्ट सेव" else "Save Draft", color = ListeningEmerald, maxLines = 1) }
                }

                // Official booking portals
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("IRCTC", "ConfirmTkt", "Ixigo").forEach { portal ->
                        OutlinedButton(
                            onClick = { superVm.intents.openTravelPortal(portal) },
                            border = BorderStroke(1.dp, DimHudLine),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text(portal, style = MaterialTheme.typography.labelSmall, color = ArcCyan, maxLines = 1) }
                    }
                }
            }
        }

        // PNR Status helper
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = pnr,
                    onValueChange = { if (it.length <= 10) pnr = it.filter(Char::isDigit) },
                    label = { Text("10-digit PNR") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GlassViolet, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.weight(1f).testTag("travel_pnr_input")
                )
                Button(
                    onClick = {
                        if (pnr.isNotBlank()) superVm.saveTravelDraft(fromStation, toStation, dateLabel, pnr, passengerNotes)
                        superVm.intents.openPnrStatus(pnr)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassViolet, contentColor = ObsidianVoid),
                    modifier = Modifier.height(50.dp).testTag("travel_pnr_button")
                ) { Text("PNR") }
            }
        }

        Text(if (isHindi) "बुकिंग / PNR इतिहास" else "Saved Travel & PNR History", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        state.travelBookings.forEach { b ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.trainQuery, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        if (b.pnr.isNotBlank()) Text("PNR: ${b.pnr}", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                        if (b.passengerNotes.isNotBlank()) Text(b.passengerNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.DELETE,
                        contentDescription = "Delete travel entry",
                        onClick = { superVm.deleteTravelBooking(b) },
                        lensSize = 32.dp,
                        tone = LiquidGlassTone.CORAL
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun FoodOrderingScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean
) {
    var dishQuery by remember { mutableStateOf("") }
    var restaurant by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("SWIGGY") }

    val totalInr = state.foodCartItems.sumOf { it.priceInr * it.quantity }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassIcon(LiquidGlassGlyph.INFO, null, size = 24.dp, tone = LiquidGlassTone.CORAL)
                Text(
                    text = if (isHindi) {
                        "डिश सर्च सीधे Swiggy / Zomato / ONDC पर खुलती है। नीचे अपना तुलना कार्ट बनाएँ — बिना आपकी पुष्टि कोई ऑर्डर या पेमेंट नहीं होता।"
                    } else {
                        "Live menus & checkout require official Swiggy/Zomato partner APIs. Search directly on Swiggy/Zomato/ONDC below and compare items in your local cart planner."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("SWIGGY", "ZOMATO", "ONDC").forEach { p ->
                        SuperAgentChip(
                            label = p,
                            selected = platform == p,
                            accent = if (p == "SWIGGY") AlertCoral else if (p == "ZOMATO") GlassViolet else ListeningEmerald,
                            onClick = { platform = p },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = dishQuery,
                    onValueChange = { dishQuery = it },
                    label = { Text(if (isHindi) "डिश / रेस्टोरेंट खोजें" else "Dish or Restaurant") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("food_dish_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = restaurant,
                        onValueChange = { restaurant = it },
                        label = { Text(if (isHindi) "रेस्टोरेंट" else "Restaurant") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        label = { Text("₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            superVm.requestConfirmation(
                                PendingConfirmationAction(
                                    title = if (isHindi) "$platform पर खोलें?" else "Open $platform Search?",
                                    summary = "Searching \"${dishQuery.ifBlank { "food" }}\" on $platform. You complete order & payment directly in the official app.",
                                    confirmLabel = if (isHindi) "खोलें" else "Open $platform",
                                    onConfirm = { superVm.intents.searchFoodPlatform(platform, dishQuery) }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("food_search_button")
                    ) { Text(if (isHindi) "सर्च करें" else "Search $platform", maxLines = 1) }

                    OutlinedButton(
                        onClick = {
                            superVm.addFoodCartItem(restaurant, dishQuery, priceText.toIntOrNull() ?: 0, platform)
                            dishQuery = ""
                            priceText = ""
                        },
                        border = BorderStroke(1.dp, ListeningEmerald),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("food_add_cart_button")
                    ) { Text(if (isHindi) "+ कार्ट" else "+ Cart", color = ListeningEmerald, maxLines = 1) }
                }
            }
        }

        // Local comparison cart
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isHindi) "तुलना कार्ट (कुल ₹$totalInr)" else "Local Cart Planner (Est. ₹$totalInr)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (state.foodCartItems.isNotEmpty()) {
                OutlinedButton(
                    onClick = superVm::clearFoodCart,
                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Clear", color = AlertCoral) }
            }
        }

        state.foodCartItems.forEach { item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.itemName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("${item.restaurant} • ${item.platform} • ₹${item.priceInr}", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                    }
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.CLOSE,
                        contentDescription = "Decrease quantity",
                        onClick = { superVm.updateFoodQty(item, -1) },
                        lensSize = 32.dp,
                        tone = LiquidGlassTone.CORAL
                    )
                    Text("${item.quantity}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.ADD,
                        contentDescription = "Increase quantity",
                        onClick = { superVm.updateFoodQty(item, 1) },
                        lensSize = 32.dp,
                        tone = LiquidGlassTone.EMERALD
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
