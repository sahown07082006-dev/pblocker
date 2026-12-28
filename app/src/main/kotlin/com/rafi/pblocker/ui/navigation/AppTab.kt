package com.rafi.pblocker.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.rafi.pblocker.ui.icons.TactileIcons

enum class AppTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Shield", TactileIcons.ShieldTimer),
    SETUP("Setup", TactileIcons.Toolkit),
    RULES("Rules", TactileIcons.GridRules),
    LOGS("Logs", TactileIcons.StatsBars)
}
