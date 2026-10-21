package com.thesis.fursight.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.ui.graphics.vector.ImageVector
import com.thesis.fursight.core.model.ReproductiveStatus

val ReproductiveStatus.icon: ImageVector
    get() = when (this) {
        ReproductiveStatus.SPAYED -> Icons.Rounded.Female
        ReproductiveStatus.NEUTERED -> Icons.Rounded.Male
        ReproductiveStatus.INTACT -> Icons.Rounded.Pets
    }
