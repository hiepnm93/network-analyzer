package com.networkanalyzer.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.networkanalyzer.R
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.ui.theme.Typography

@Composable
fun AppDrawer(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight(),
        drawerContainerColor = Background
    ) {
        // Header
        Column(
            modifier = Modifier
                .background(Card)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .width(280.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = Typography.titleLarge.copy(color = Primary)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_version),
                style = Typography.bodyMedium.copy(color = TextSecondary)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main menu items
        Screen.mainScreens.forEach { screen ->
            val selected = screen == currentScreen
            NavigationDrawerItem(
                label = {
                    Text(
                        text = screen.title,
                        color = if (selected) Primary else TextPrimary
                    )
                },
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = if (selected) Primary else TextSecondary
                    )
                },
                selected = selected,
                onClick = { onScreenSelected(screen) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Card,
                    unselectedContainerColor = Background
                ),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = TextSecondary.copy(alpha = 0.3f)
        )

        // Bottom items
        Screen.bottomScreens.forEach { screen ->
            val selected = screen == currentScreen
            NavigationDrawerItem(
                label = {
                    Text(
                        text = screen.title,
                        color = if (selected) Primary else TextPrimary
                    )
                },
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = if (selected) Primary else TextSecondary
                    )
                },
                selected = selected,
                onClick = { onScreenSelected(screen) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Card,
                    unselectedContainerColor = Background
                ),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}
