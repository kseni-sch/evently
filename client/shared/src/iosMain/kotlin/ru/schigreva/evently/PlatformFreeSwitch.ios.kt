package ru.schigreva.evently

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UISwitch

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
internal actual fun PlatformFreeSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val updateChecked = rememberUpdatedState(onCheckedChange)
    val nativeSwitch = remember {
        val control = object : UISwitch(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
            @ObjCAction
            fun valueChanged() {
                updateChecked.value(isOn())
            }
        }
        control.onTintColor = UIColor(
            red = Plum.red.toDouble(), green = Plum.green.toDouble(), blue = Plum.blue.toDouble(), alpha = 1.0,
        )
        control.layer.cornerRadius = control.intrinsicContentSize.useContents { height / 2 }
        control.layer.borderColor = UIColor(
            red = Plum.red.toDouble(), green = Plum.green.toDouble(), blue = Plum.blue.toDouble(), alpha = 0.52,
        ).CGColor
        control.addTarget(control, NSSelectorFromString(control::valueChanged.name), UIControlEventValueChanged)
        control.setOn(checked, animated = false)
        control
    }
    val switchSize = nativeSwitch.intrinsicContentSize.useContents { Modifier.size(width.dp, height.dp) }
    UIKitView(
        factory = { nativeSwitch },
        modifier = switchSize,
        properties = UIKitInteropProperties(placedAsOverlay = true),
        update = { control ->
            if (control.isOn() != checked) control.setOn(checked, animated = true)
            control.layer.borderWidth = if (checked) 0.0 else 1.0
        },
    )
}
