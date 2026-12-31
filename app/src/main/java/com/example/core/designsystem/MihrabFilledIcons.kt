package androidx.compose.material.icons.filled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Lightweight Material Filled 24dp vector subset for Mihrab bottom navigation active icons.
 */

val Icons.Filled.AccountBalanceWallet: ImageVector
    get() = _accountBalanceWalletFilled ?: materialIcon(name = "Filled.AccountBalanceWallet") {
        materialPath {
            moveTo(21f, 18f); verticalLineToRelative(1f); curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f); horizontalLineTo(5f)
            curveToRelative(-1.11f, 0f, -2f, -0.9f, -2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, 0.89f, -2f, 2f, -2f)
            horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f); verticalLineToRelative(1f); horizontalLineToRelative(-9f)
            curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(8f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(9f); close()
            moveTo(12f, 16f); horizontalLineToRelative(10f); verticalLineTo(8f); horizontalLineTo(12f); verticalLineToRelative(8f); close()
            moveTo(16f, 13.5f); curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f); reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f); reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f); close()
        }
    }.also { _accountBalanceWalletFilled = it }
private var _accountBalanceWalletFilled: ImageVector? = null

val Icons.Filled.GridView: ImageVector
    get() = _gridViewFilled ?: materialIcon(name = "Filled.GridView") {
        materialPath {
            moveTo(3f, 3f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(3f); close()
            moveTo(3f, 13f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(3f); close()
            moveTo(13f, 3f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(13f); close()
            moveTo(13f, 13f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(13f); close()
        }
    }.also { _gridViewFilled = it }
private var _gridViewFilled: ImageVector? = null

val Icons.Filled.People: ImageVector
    get() = _peopleFilled ?: materialIcon(name = "Filled.People") {
        materialPath {
            moveTo(16f, 11f); curveToRelative(1.66f, 0f, 2.99f, -1.34f, 2.99f, -3f); reflectiveCurveTo(17.66f, 5f, 16f, 5f)
            curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f); reflectiveCurveToRelative(1.34f, 3f, 3f, 3f); close()
            moveTo(8f, 11f); curveToRelative(1.66f, 0f, 2.99f, -1.34f, 2.99f, -3f); reflectiveCurveTo(9.66f, 5f, 8f, 5f)
            curveTo(6.34f, 5f, 5f, 6.34f, 5f, 8f); reflectiveCurveToRelative(1.34f, 3f, 3f, 3f); close()
            moveTo(8f, 13f); curveToRelative(-2.33f, 0f, -7f, 1.17f, -7f, 3.5f); verticalLineTo(19f); horizontalLineToRelative(14f)
            verticalLineToRelative(-2.5f); curveToRelative(0f, -2.33f, -4.67f, -3.5f, -7f, -3.5f); close()
            moveTo(16f, 13f); curveToRelative(-0.29f, 0f, -0.62f, 0.02f, -0.97f, 0.05f)
            curveToRelative(1.16f, 0.84f, 1.97f, 1.97f, 1.97f, 3.45f); verticalLineTo(19f); horizontalLineToRelative(6f)
            verticalLineToRelative(-2.5f); curveToRelative(0f, -2.33f, -4.67f, -3.5f, -7f, -3.5f); close()
        }
    }.also { _peopleFilled = it }
private var _peopleFilled: ImageVector? = null

val Icons.Filled.Schedule: ImageVector
    get() = _scheduleFilled ?: materialIcon(name = "Filled.Schedule") {
        materialPath {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(15.29f, 16.71f); lineTo(11f, 12.41f); verticalLineTo(7f); horizontalLineToRelative(2f)
            verticalLineToRelative(4.59f); lineToRelative(3.71f, 3.71f); lineToRelative(-1.42f, 1.41f); close()
        }
    }.also { _scheduleFilled = it }
private var _scheduleFilled: ImageVector? = null
