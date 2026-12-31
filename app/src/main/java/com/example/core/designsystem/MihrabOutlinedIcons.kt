package androidx.compose.material.icons.outlined

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Lightweight, tree-shaken subset of Material Outlined 24dp vector icons used by Mihrab.
 * Replaces the ~56 MB uncompressed DEX `material-icons-extended` dependency so both debug and
 * release APKs remain small (~4-6 MB) and install in ~2 seconds on physical Android devices.
 */

val Icons.Outlined.AccountBalance: ImageVector
    get() = _accountBalance ?: materialIcon(name = "Outlined.AccountBalance") {
        materialPath {
            moveTo(6.5f, 10f); horizontalLineToRelative(-2f); verticalLineToRelative(7f); horizontalLineToRelative(2f); close()
            moveTo(12.5f, 10f); horizontalLineToRelative(-2f); verticalLineToRelative(7f); horizontalLineToRelative(2f); close()
            moveTo(21f, 19f); horizontalLineTo(2f); verticalLineToRelative(2f); horizontalLineToRelative(19f); close()
            moveTo(18.5f, 10f); horizontalLineToRelative(-2f); verticalLineToRelative(7f); horizontalLineToRelative(2f); close()
            moveTo(11.5f, 3.26f); lineTo(16.71f, 6f); horizontalLineTo(6.29f); lineTo(11.5f, 3.26f); close()
            moveTo(11.5f, 1f); lineTo(2f, 6f); verticalLineToRelative(2f); horizontalLineToRelative(19f); verticalLineTo(6f); lineTo(11.5f, 1f); close()
        }
    }.also { _accountBalance = it }
private var _accountBalance: ImageVector? = null

val Icons.Outlined.AccountBalanceWallet: ImageVector
    get() = _accountBalanceWallet ?: materialIcon(name = "Outlined.AccountBalanceWallet") {
        materialPath {
            moveTo(21f, 7.28f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); horizontalLineTo(5f)
            curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-2.28f)
            curveToRelative(0.59f, -0.35f, 1f, -0.98f, 1f, -1.72f); verticalLineTo(9f); curveToRelative(0f, -0.74f, -0.41f, -1.37f, -1f, -1.72f); close()
            moveTo(20f, 9f); verticalLineToRelative(6f); horizontalLineToRelative(-7f); verticalLineTo(9f); horizontalLineToRelative(7f); close()
            moveTo(5f, 19f); verticalLineTo(5f); horizontalLineToRelative(14f); verticalLineToRelative(2f); horizontalLineToRelative(-6f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(6f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineTo(5f); close()
            moveTo(16f, 12f); curveToRelative(0.83f, 0f, 1.5f, -0.67f, 1.5f, -1.5f); curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
            curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f); curveToRelative(0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f); close()
        }
    }.also { _accountBalanceWallet = it }
private var _accountBalanceWallet: ImageVector? = null

val Icons.Outlined.AddBusiness: ImageVector
    get() = _addBusiness ?: materialIcon(name = "Outlined.AddBusiness") {
        materialPath {
            moveTo(2f, 4f); horizontalLineToRelative(15f); verticalLineToRelative(2f); horizontalLineTo(2f); close()
            moveTo(15f, 17f); horizontalLineToRelative(2f); verticalLineToRelative(-3f); horizontalLineToRelative(1f); verticalLineToRelative(-2f)
            lineToRelative(-1f, -5f); horizontalLineTo(2f); lineToRelative(-1f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(1f)
            verticalLineToRelative(6f); horizontalLineToRelative(9f); verticalLineToRelative(-6f); horizontalLineToRelative(4f); verticalLineToRelative(3f); close()
            moveTo(9f, 18f); horizontalLineTo(4f); verticalLineToRelative(-4f); horizontalLineToRelative(5f); verticalLineToRelative(4f); close()
            moveTo(20f, 18f); verticalLineToRelative(-3f); horizontalLineToRelative(-2f); verticalLineToRelative(3f); horizontalLineToRelative(-3f)
            verticalLineToRelative(2f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineToRelative(-3f)
            horizontalLineToRelative(3f); verticalLineToRelative(-2f); close()
        }
    }.also { _addBusiness = it }
private var _addBusiness: ImageVector? = null

val Icons.Outlined.AddCircleOutline: ImageVector
    get() = _addCircleOutline ?: materialIcon(name = "Outlined.AddCircleOutline") {
        materialPath {
            moveTo(13f, 7f); horizontalLineToRelative(-2f); verticalLineToRelative(4f); horizontalLineTo(7f); verticalLineToRelative(2f)
            horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineToRelative(-4f)
            horizontalLineToRelative(4f); verticalLineToRelative(-2f); horizontalLineToRelative(-4f); close()
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f); reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f); reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.59f, 8f, 8f); reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f); close()
        }
    }.also { _addCircleOutline = it }
private var _addCircleOutline: ImageVector? = null

val Icons.Outlined.Backup: ImageVector
    get() = _backup ?: materialIcon(name = "Outlined.Backup") {
        materialPath {
            moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f); curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f); horizontalLineToRelative(13f)
            curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f); curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
            moveTo(19f, 18f); horizontalLineTo(6f); curveToRelative(-2.21f, 0f, -4f, -1.79f, -4f, -4f)
            curveToRelative(0f, -2.05f, 1.53f, -3.76f, 3.56f, -3.97f); lineToRelative(1.07f, -0.11f); lineToRelative(0.5f, -0.95f)
            curveTo(8.08f, 7.14f, 9.94f, 6f, 12f, 6f); curveToRelative(2.62f, 0f, 4.88f, 1.86f, 5.39f, 4.43f)
            lineToRelative(0.3f, 1.5f); lineToRelative(1.53f, 0.11f); curveToRelative(1.56f, 0.1f, 2.78f, 1.41f, 2.78f, 2.96f)
            curveToRelative(0f, 1.65f, -1.35f, 3f, -3f, 3f); close()
            moveTo(8f, 13f); horizontalLineToRelative(2.55f); verticalLineToRelative(3f); horizontalLineToRelative(2.9f); verticalLineToRelative(-3f)
            horizontalLineTo(16f); lineToRelative(-4f, -4f); close()
        }
    }.also { _backup = it }
private var _backup: ImageVector? = null

val Icons.Outlined.Badge: ImageVector
    get() = _badge ?: materialIcon(name = "Outlined.Badge") {
        materialPath {
            moveTo(14f, 12f); horizontalLineToRelative(4f); verticalLineToRelative(1.5f); horizontalLineToRelative(-4f); close()
            moveTo(14f, 15f); horizontalLineToRelative(4f); verticalLineToRelative(1.5f); horizontalLineToRelative(-4f); close()
            moveTo(20f, 7f); horizontalLineToRelative(-5f); verticalLineTo(4f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            horizontalLineToRelative(-2f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(3f); horizontalLineTo(4f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(11f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(9f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(11f, 4f); horizontalLineToRelative(2f); verticalLineToRelative(5f); horizontalLineToRelative(-2f); verticalLineTo(4f); close()
            moveTo(20f, 20f); horizontalLineTo(4f); verticalLineTo(9f); horizontalLineToRelative(5f); verticalLineToRelative(1f)
            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f); horizontalLineToRelative(4f); curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
            verticalLineTo(9f); horizontalLineToRelative(5f); verticalLineToRelative(11f); close()
            moveTo(9f, 13.5f); curveToRelative(0.83f, 0f, 1.5f, -0.67f, 1.5f, -1.5f); reflectiveCurveTo(9.83f, 10.5f, 9f, 10.5f)
            reflectiveCurveTo(7.5f, 11.17f, 7.5f, 12f); reflectiveCurveTo(8.17f, 13.5f, 9f, 13.5f); close()
            moveTo(6f, 18f); horizontalLineToRelative(6f); verticalLineToRelative(-1.2f); curveToRelative(0f, -1.2f, -2f, -1.8f, -3f, -1.8f)
            reflectiveCurveToRelative(-3f, 0.6f, -3f, 1.8f); verticalLineTo(18f); close()
        }
    }.also { _badge = it }
private var _badge: ImageVector? = null

val Icons.Outlined.Block: ImageVector
    get() = _block ?: materialIcon(name = "Outlined.Block") {
        materialPath {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f); reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
            moveTo(4f, 12f); curveToRelative(0f, -4.42f, 3.58f, -8f, 8f, -8f); curveToRelative(1.85f, 0f, 3.55f, 0.63f, 4.9f, 1.69f)
            lineTo(5.69f, 16.9f); curveTo(4.63f, 15.55f, 4f, 13.85f, 4f, 12f); close()
            moveTo(12f, 20f); curveToRelative(-1.85f, 0f, -3.55f, -0.63f, -4.9f, -1.69f); lineTo(18.31f, 7.1f)
            curveTo(19.37f, 8.45f, 20f, 10.15f, 20f, 12f); curveToRelative(0f, 4.42f, -3.58f, 8f, -8f, 8f); close()
        }
    }.also { _block = it }
private var _block: ImageVector? = null

val Icons.Outlined.Campaign: ImageVector
    get() = _campaign ?: materialIcon(name = "Outlined.Campaign") {
        materialPath {
            moveTo(18f, 11f); verticalLineToRelative(2f); horizontalLineToRelative(4f); verticalLineToRelative(-2f); horizontalLineToRelative(-4f); close()
            moveTo(16f, 17.61f); curveToRelative(0.96f, 0.71f, 2.21f, 1.65f, 3.2f, 2.39f); lineToRelative(1.2f, -1.6f)
            curveToRelative(-0.99f, -0.74f, -2.24f, -1.68f, -3.2f, -2.4f); lineTo(16f, 17.61f); close()
            moveTo(20.4f, 5.6f); lineTo(19.2f, 4f); curveToRelative(-0.99f, 0.74f, -2.24f, 1.68f, -3.2f, 2.4f)
            lineToRelative(1.2f, 1.6f); curveTo(18.16f, 7.28f, 19.41f, 6.35f, 20.4f, 5.6f); close()
            moveTo(4f, 9f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(2f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(1f); verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineToRelative(-4f); horizontalLineToRelative(1f)
            lineToRelative(5f, 3f); verticalLineTo(6f); lineTo(8f, 9f); horizontalLineTo(4f); close()
            moveTo(11f, 14.47f); lineTo(8.55f, 13f); horizontalLineTo(4f); verticalLineToRelative(-2f); horizontalLineToRelative(4.55f)
            lineTo(11f, 9.53f); verticalLineTo(14.47f); close()
        }
    }.also { _campaign = it }
private var _campaign: ImageVector? = null

val Icons.Outlined.Cancel: ImageVector
    get() = _cancel ?: materialIcon(name = "Outlined.Cancel") {
        materialPath {
            moveTo(12f, 2f); curveTo(6.47f, 2f, 2f, 6.47f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.47f, 10f, -10f); reflectiveCurveTo(17.53f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f); reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.59f, 8f, 8f); reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f); close()
            moveTo(15.59f, 7f); lineTo(12f, 10.59f); lineTo(8.41f, 7f); lineTo(7f, 8.41f); lineTo(10.59f, 12f)
            lineTo(7f, 15.59f); lineTo(8.41f, 17f); lineTo(12f, 13.41f); lineTo(15.59f, 17f); lineTo(17f, 15.59f)
            lineTo(13.41f, 12f); lineTo(17f, 8.41f); close()
        }
    }.also { _cancel = it }
private var _cancel: ImageVector? = null

val Icons.Outlined.ChevronRight: ImageVector
    get() = _chevronRight ?: materialIcon(name = "Outlined.ChevronRight") {
        materialPath {
            moveTo(10f, 6f); lineTo(8.59f, 7.41f); lineTo(13.17f, 12f); lineToRelative(-4.58f, 4.59f)
            lineTo(10f, 18f); lineToRelative(6f, -6f); close()
        }
    }.also { _chevronRight = it }
private var _chevronRight: ImageVector? = null

val Icons.Outlined.ErrorOutline: ImageVector
    get() = _errorOutline ?: materialIcon(name = "Outlined.ErrorOutline") {
        materialPath {
            moveTo(11f, 15f); horizontalLineToRelative(2f); verticalLineToRelative(2f); horizontalLineToRelative(-2f); close()
            moveTo(11f, 7f); horizontalLineToRelative(2f); verticalLineToRelative(6f); horizontalLineToRelative(-2f); close()
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.58f, 8f, 8f); reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
        }
    }.also { _errorOutline = it }
private var _errorOutline: ImageVector? = null

val Icons.Outlined.EventNote: ImageVector
    get() = _eventNote ?: materialIcon(name = "Outlined.EventNote") {
        materialPath {
            moveTo(19f, 3f); horizontalLineToRelative(-1f); verticalLineTo(1f); horizontalLineToRelative(-2f); verticalLineToRelative(2f)
            horizontalLineTo(8f); verticalLineTo(1f); horizontalLineTo(6f); verticalLineToRelative(2f); horizontalLineTo(5f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(9f); horizontalLineToRelative(14f); verticalLineToRelative(10f); close()
            moveTo(19f, 7f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(14f); verticalLineToRelative(2f); close()
            moveTo(7f, 11f); horizontalLineToRelative(10f); verticalLineToRelative(2f); horizontalLineTo(7f); close()
            moveTo(7f, 15f); horizontalLineToRelative(7f); verticalLineToRelative(2f); horizontalLineTo(7f); close()
        }
    }.also { _eventNote = it }
private var _eventNote: ImageVector? = null

val Icons.Outlined.FactCheck: ImageVector
    get() = _factCheck ?: materialIcon(name = "Outlined.FactCheck") {
        materialPath {
            moveTo(20f, 3f); horizontalLineTo(4f); curveTo(2.9f, 3f, 2f, 3.9f, 2f, 5f); verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(5f); curveTo(22f, 3.9f, 21.1f, 3f, 20f, 3f); close()
            moveTo(20f, 19f); horizontalLineTo(4f); verticalLineTo(5f); horizontalLineToRelative(16f); verticalLineTo(19f); close()
            moveTo(19.41f, 10.42f); lineTo(17.99f, 9f); lineToRelative(-3.17f, 3.17f); lineToRelative(-1.41f, -1.42f)
            lineTo(12f, 12.16f); lineTo(14.82f, 15f); close()
            moveTo(5f, 7f); horizontalLineToRelative(5f); verticalLineToRelative(2f); horizontalLineTo(5f); close()
            moveTo(5f, 11f); horizontalLineToRelative(5f); verticalLineToRelative(2f); horizontalLineTo(5f); close()
            moveTo(5f, 15f); horizontalLineToRelative(5f); verticalLineToRelative(2f); horizontalLineTo(5f); close()
        }
    }.also { _factCheck = it }
private var _factCheck: ImageVector? = null

val Icons.Outlined.FolderOpen: ImageVector
    get() = _folderOpen ?: materialIcon(name = "Outlined.FolderOpen") {
        materialPath {
            moveTo(20f, 6f); horizontalLineToRelative(-8f); lineToRelative(-2f, -2f); horizontalLineTo(4f)
            curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f); lineTo(2f, 18f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(8f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(8f); horizontalLineToRelative(16f); verticalLineToRelative(10f); close()
        }
    }.also { _folderOpen = it }
private var _folderOpen: ImageVector? = null

val Icons.Outlined.GridView: ImageVector
    get() = _gridView ?: materialIcon(name = "Outlined.GridView") {
        materialPath {
            moveTo(3f, 3f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(3f); close()
            moveTo(9f, 9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(4f); verticalLineTo(9f); close()
            moveTo(3f, 13f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineToRelative(-8f); horizontalLineTo(3f); close()
            moveTo(9f, 19f); horizontalLineTo(5f); verticalLineToRelative(-4f); horizontalLineToRelative(4f); verticalLineTo(19f); close()
            moveTo(13f, 3f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(13f); close()
            moveTo(19f, 9f); horizontalLineToRelative(-4f); verticalLineTo(5f); horizontalLineToRelative(4f); verticalLineTo(9f); close()
            moveTo(13f, 13f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineToRelative(-8f); horizontalLineTo(13f); close()
            moveTo(19f, 19f); horizontalLineToRelative(-4f); verticalLineToRelative(-4f); horizontalLineToRelative(4f); verticalLineTo(19f); close()
        }
    }.also { _gridView = it }
private var _gridView: ImageVector? = null

val Icons.Outlined.Groups: ImageVector
    get() = _groups ?: materialIcon(name = "Outlined.Groups") {
        materialPath {
            moveTo(12f, 6f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f); reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
            reflectiveCurveToRelative(-2f, -0.9f, -2f, -2f); reflectiveCurveTo(10.9f, 6f, 12f, 6f); close()
            moveTo(12f, 12f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); reflectiveCurveToRelative(-1.79f, -4f, -4f, -4f)
            reflectiveCurveToRelative(-4f, 1.79f, -4f, 4f); reflectiveCurveTo(9.79f, 12f, 12f, 12f); close()
            moveTo(12f, 14f); curveToRelative(-2.67f, 0f, -8f, 1.34f, -8f, 4f); verticalLineToRelative(2f); horizontalLineToRelative(16f)
            verticalLineToRelative(-2f); curveTo(20f, 15.34f, 14.67f, 14f, 12f, 14f); close()
            moveTo(6f, 18f); curveToRelative(0.22f, -0.72f, 3.31f, -2f, 6f, -2f); curveToRelative(2.7f, 0f, 5.8f, 1.29f, 6f, 2f); horizontalLineTo(6f); close()
        }
    }.also { _groups = it }
private var _groups: ImageVector? = null

val Icons.Outlined.Handshake: ImageVector
    get() = _handshake ?: materialIcon(name = "Outlined.Handshake") {
        materialPath {
            moveTo(12.22f, 19.85f); curveToRelative(-0.18f, 0.18f, -0.5f, 0.21f, -0.71f, 0f)
            curveToRelative(-0.18f, -0.18f, -0.21f, -0.5f, 0f, -0.71f); lineToRelative(3.39f, -3.39f); lineToRelative(-1.41f, -1.41f)
            lineToRelative(-3.39f, 3.39f); curveToRelative(-0.19f, 0.2f, -0.51f, 0.19f, -0.71f, 0f)
            curveToRelative(-0.21f, -0.21f, -0.18f, -0.53f, 0f, -0.71f); lineToRelative(3.39f, -3.39f); lineToRelative(-1.41f, -1.41f)
            lineToRelative(-3.39f, 3.39f); curveToRelative(-0.18f, 0.18f, -0.5f, 0.21f, -0.71f, 0f)
            curveToRelative(-0.19f, -0.19f, -0.19f, -0.51f, 0f, -0.71f); lineToRelative(3.39f, -3.39f); lineTo(9.24f, 10.1f)
            lineTo(5.85f, 13.5f); curveToRelative(-0.18f, 0.18f, -0.5f, 0.21f, -0.71f, 0f)
            curveToRelative(-0.19f, -0.2f, -0.19f, -0.51f, 0f, -0.71f); lineTo(9.52f, 8.4f); lineToRelative(1.87f, 1.86f)
            curveToRelative(0.95f, 0.95f, 2.59f, 0.94f, 3.54f, 0f); curveToRelative(0.98f, -0.98f, 0.98f, -2.56f, 0f, -3.54f)
            lineToRelative(-1.86f, -1.86f); lineToRelative(0.28f, -0.28f); curveToRelative(0.78f, -0.78f, 2.05f, -0.78f, 2.83f, 0f)
            lineToRelative(4.24f, 4.24f); curveToRelative(0.78f, 0.78f, 0.78f, 2.05f, 0f, 2.83f); lineTo(12.22f, 19.85f); close()
            moveTo(21.83f, 13.07f); lineTo(13.63f, 21.26f); curveToRelative(-0.94f, 0.94f, -2.47f, 0.94f, -3.41f, 0f)
            lineTo(2.17f, 13.21f); curveToRelative(-1.56f, -1.56f, -1.56f, -4.09f, 0f, -5.66f); lineToRelative(4.24f, -4.24f)
            curveToRelative(1.56f, -1.56f, 4.09f, -1.56f, 5.66f, 0f); lineToRelative(1.41f, 1.41f); lineToRelative(1.41f, -1.41f)
            curveToRelative(1.56f, -1.56f, 4.09f, -1.56f, 5.66f, 0f); lineToRelative(1.28f, 1.28f)
            curveTo(23.39f, 8.98f, 23.39f, 11.51f, 21.83f, 13.07f); close()
        }
    }.also { _handshake = it }
private var _handshake: ImageVector? = null

val Icons.Outlined.History: ImageVector
    get() = _history ?: materialIcon(name = "Outlined.History") {
        materialPath {
            moveTo(13f, 3f); curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f); horizontalLineTo(1f); lineToRelative(3.89f, 3.89f)
            lineToRelative(0.07f, 0.14f); lineTo(9f, 12f); horizontalLineTo(6f); curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f)
            reflectiveCurveToRelative(7f, 3.13f, 7f, 7f); reflectiveCurveToRelative(-3.13f, 7f, -7f, 7f)
            curveToRelative(-1.93f, 0f, -3.68f, -0.79f, -4.94f, -2.06f); lineToRelative(-1.42f, 1.42f)
            curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f); curveToRelative(4.97f, 0f, 9f, -4.03f, 9f, -9f); reflectiveCurveToRelative(-4.03f, -9f, -9f, -9f); close()
            moveTo(12f, 8f); verticalLineToRelative(5f); lineToRelative(4.25f, 2.52f); lineToRelative(0.77f, -1.28f)
            lineToRelative(-3.52f, -2.09f); verticalLineTo(8f); horizontalLineTo(12f); close()
        }
    }.also { _history = it }
private var _history: ImageVector? = null

val Icons.Outlined.HourglassEmpty: ImageVector
    get() = _hourglassEmpty ?: materialIcon(name = "Outlined.HourglassEmpty") {
        materialPath {
            moveTo(6f, 2f); verticalLineToRelative(6f); horizontalLineToRelative(0.01f); lineTo(6f, 8.01f); lineTo(10f, 12f)
            lineToRelative(-4f, 4f); lineToRelative(0.01f, 0.01f); horizontalLineTo(6f); verticalLineTo(22f); horizontalLineToRelative(12f)
            verticalLineToRelative(-5.99f); horizontalLineToRelative(-0.01f); lineTo(18f, 16f); lineToRelative(-4f, -4f)
            lineToRelative(4f, -3.99f); lineToRelative(-0.01f, -0.01f); horizontalLineTo(18f); verticalLineTo(2f); horizontalLineTo(6f); close()
            moveTo(16f, 16.5f); verticalLineTo(20f); horizontalLineTo(8f); verticalLineToRelative(-3.5f); lineToRelative(4f, -4f); lineToRelative(4f, 4f); close()
            moveTo(12f, 11.5f); lineToRelative(-4f, -4f); verticalLineTo(4f); horizontalLineToRelative(8f); verticalLineToRelative(3.5f); lineToRelative(-4f, 4f); close()
        }
    }.also { _hourglassEmpty = it }
private var _hourglassEmpty: ImageVector? = null

val Icons.Outlined.Inventory2: ImageVector
    get() = _inventory2 ?: materialIcon(name = "Outlined.Inventory2") {
        materialPath {
            moveTo(20f, 2f); horizontalLineTo(4f); curveTo(3f, 2f, 2f, 2.9f, 2f, 4f); verticalLineToRelative(3.01f)
            curveTo(2f, 7.73f, 2.43f, 8.35f, 3f, 8.7f); verticalLineTo(20f); curveToRelative(0f, 1.1f, 1.1f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); curveToRelative(0.9f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(8.7f)
            curveToRelative(0.57f, -0.35f, 1f, -0.97f, 1f, -1.69f); verticalLineTo(4f); curveTo(22f, 2.9f, 21f, 2f, 20f, 2f); close()
            moveTo(19f, 20f); horizontalLineTo(5f); verticalLineTo(9f); horizontalLineToRelative(14f); verticalLineTo(20f); close()
            moveTo(20f, 7f); horizontalLineTo(4f); verticalLineTo(4f); horizontalLineToRelative(16f); verticalLineTo(7f); close()
            moveTo(9f, 12f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineTo(9f); close()
        }
    }.also { _inventory2 = it }
private var _inventory2: ImageVector? = null

val Icons.Outlined.LockOpen: ImageVector
    get() = _lockOpen ?: materialIcon(name = "Outlined.LockOpen") {
        materialPath {
            moveTo(18f, 8f); horizontalLineToRelative(-1f); verticalLineTo(6f); curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f)
            reflectiveCurveTo(7f, 3.24f, 7f, 6f); horizontalLineToRelative(2f); curveToRelative(0f, -1.66f, 1.34f, -3f, 3f, -3f)
            reflectiveCurveToRelative(3f, 1.34f, 3f, 3f); verticalLineToRelative(2f); horizontalLineTo(6f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(10f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(10f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(18f, 20f); horizontalLineTo(6f); verticalLineTo(10f); horizontalLineToRelative(12f); verticalLineToRelative(10f); close()
            moveTo(12f, 17f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
            reflectiveCurveToRelative(-2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f); close()
        }
    }.also { _lockOpen = it }
private var _lockOpen: ImageVector? = null

val Icons.Outlined.MenuBook: ImageVector
    get() = _menuBook ?: materialIcon(name = "Outlined.MenuBook") {
        materialPath {
            moveTo(21f, 5f); curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
            curveToRelative(-1.95f, 0f, -4.05f, 0.4f, -5.5f, 1.5f); curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
            reflectiveCurveTo(2.45f, 4.9f, 1f, 6f); verticalLineToRelative(14.65f); curveToRelative(0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
            curveToRelative(0.1f, 0f, 0.15f, -0.05f, 0.25f, -0.05f); curveTo(3.1f, 20.45f, 5.05f, 20f, 6.5f, 20f)
            curveToRelative(1.95f, 0f, 4.05f, 0.4f, 5.5f, 1.5f); curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
            curveToRelative(1.65f, 0f, 3.35f, 0.3f, 4.75f, 1.05f); curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
            curveToRelative(0.25f, 0f, 0.5f, -0.25f, 0.5f, -0.5f); verticalLineTo(6f); curveToRelative(-0.6f, -0.45f, -1.25f, -0.75f, -2f, -1f); close()
            moveTo(21f, 18.5f); curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
            curveToRelative(-1.7f, 0f, -4.15f, 0.65f, -5.5f, 1.5f); verticalLineTo(8f); curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
            curveToRelative(1.2f, 0f, 2.4f, 0.15f, 3.5f, 0.5f); verticalLineTo(18.5f); close()
        }
    }.also { _menuBook = it }
private var _menuBook: ImageVector? = null

val Icons.Outlined.Payments: ImageVector
    get() = _payments ?: materialIcon(name = "Outlined.Payments") {
        materialPath {
            moveTo(19f, 14f); verticalLineTo(6f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); horizontalLineTo(3f)
            curveTo(1.9f, 4f, 1f, 4.9f, 1f, 6f); verticalLineToRelative(8f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); curveTo(18.1f, 16f, 19f, 15.1f, 19f, 14f); close()
            moveTo(17f, 14f); horizontalLineTo(3f); verticalLineTo(6f); horizontalLineToRelative(14f); verticalLineTo(14f); close()
            moveTo(10f, 7f); curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f); reflectiveCurveToRelative(1.34f, 3f, 3f, 3f)
            reflectiveCurveToRelative(3f, -1.34f, 3f, -3f); reflectiveCurveTo(11.66f, 7f, 10f, 7f); close()
            moveTo(23f, 7f); verticalLineToRelative(11f); curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f); horizontalLineTo(4f)
            verticalLineToRelative(-2f); horizontalLineToRelative(17f); verticalLineTo(7f); horizontalLineTo(23f); close()
        }
    }.also { _payments = it }
private var _payments: ImageVector? = null

val Icons.Outlined.People: ImageVector
    get() = _people ?: materialIcon(name = "Outlined.People") {
        materialPath {
            moveTo(9f, 13.75f); curveToRelative(-2.34f, 0f, -7f, 1.17f, -7f, 3.5f); verticalLineTo(19f); horizontalLineToRelative(14f)
            verticalLineToRelative(-1.75f); curveToRelative(0f, -2.33f, -4.66f, -3.5f, -7f, -3.5f); close()
            moveTo(4.34f, 17f); curveToRelative(0.84f, -0.58f, 2.87f, -1.25f, 4.66f, -1.25f)
            reflectiveCurveToRelative(3.82f, 0.67f, 4.66f, 1.25f); horizontalLineTo(4.34f); close()
            moveTo(9f, 12f); curveToRelative(1.93f, 0f, 3.5f, -1.57f, 3.5f, -3.5f); reflectiveCurveTo(10.93f, 5f, 9f, 5f)
            reflectiveCurveTo(5.5f, 6.57f, 5.5f, 8.5f); reflectiveCurveTo(7.07f, 12f, 9f, 12f); close()
            moveTo(9f, 7f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f); reflectiveCurveTo(9.83f, 10f, 9f, 10f)
            reflectiveCurveToRelative(-1.5f, -0.67f, -1.5f, -1.5f); reflectiveCurveTo(8.17f, 7f, 9f, 7f); close()
            moveTo(16.04f, 13.81f); curveToRelative(1.16f, 0.84f, 1.96f, 1.96f, 1.96f, 3.44f); verticalLineTo(19f); horizontalLineToRelative(4f)
            verticalLineToRelative(-1.75f); curveToRelative(0f, -2.02f, -3.5f, -3.17f, -5.96f, -3.44f); close()
            moveTo(15f, 12f); curveToRelative(1.93f, 0f, 3.5f, -1.57f, 3.5f, -3.5f); reflectiveCurveTo(16.93f, 5f, 15f, 5f)
            curveToRelative(-0.54f, 0f, -1.04f, 0.13f, -1.5f, 0.35f); curveToRelative(0.63f, 0.89f, 1f, 1.98f, 1f, 3.15f)
            reflectiveCurveToRelative(-0.37f, 2.26f, -1f, 3.15f); curveToRelative(0.46f, 0.22f, 0.96f, 0.35f, 1.5f, 0.35f); close()
        }
    }.also { _people = it }
private var _people: ImageVector? = null

val Icons.Outlined.PeopleOutline: ImageVector
    get() = Icons.Outlined.People

val Icons.Outlined.PersonAdd: ImageVector
    get() = _personAdd ?: materialIcon(name = "Outlined.PersonAdd") {
        materialPath {
            moveTo(15f, 12f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); reflectiveCurveToRelative(-1.79f, -4f, -4f, -4f)
            reflectiveCurveToRelative(-4f, 1.79f, -4f, 4f); reflectiveCurveToRelative(1.79f, 4f, 4f, 4f); close()
            moveTo(15f, 6f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f); reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
            reflectiveCurveToRelative(-2f, -0.9f, -2f, -2f); reflectiveCurveToRelative(0.9f, -2f, 2f, -2f); close()
            moveTo(15f, 14f); curveToRelative(-2.67f, 0f, -8f, 1.34f, -8f, 4f); verticalLineToRelative(2f); horizontalLineToRelative(16f)
            verticalLineToRelative(-2f); curveToRelative(0f, -2.66f, -5.33f, -4f, -8f, -4f); close()
            moveTo(9f, 18f); curveToRelative(0.22f, -0.72f, 3.31f, -2f, 6f, -2f); curveToRelative(2.7f, 0f, 5.8f, 1.29f, 6f, 2f); horizontalLineTo(9f); close()
            moveTo(6f, 10f); verticalLineTo(7f); horizontalLineTo(4f); verticalLineToRelative(3f); horizontalLineTo(1f)
            verticalLineToRelative(2f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f)
            verticalLineToRelative(-3f); horizontalLineToRelative(3f); verticalLineToRelative(-2f); close()
        }
    }.also { _personAdd = it }
private var _personAdd: ImageVector? = null

val Icons.Outlined.PhotoLibrary: ImageVector
    get() = _photoLibrary ?: materialIcon(name = "Outlined.PhotoLibrary") {
        materialPath {
            moveTo(20f, 4f); verticalLineToRelative(12f); horizontalLineTo(8f); verticalLineTo(4f); horizontalLineToRelative(12f)
            moveTo(20f, 2f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(4f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(11.5f, 11.67f); lineToRelative(1.69f, 2.26f); lineToRelative(2.48f, -3.1f); lineTo(19f, 15f); horizontalLineTo(9f); close()
            moveTo(2f, 6f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f)
            verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(6f); horizontalLineTo(2f); close()
        }
    }.also { _photoLibrary = it }
private var _photoLibrary: ImageVector? = null

val Icons.Outlined.PictureAsPdf: ImageVector
    get() = _pictureAsPdf ?: materialIcon(name = "Outlined.PictureAsPdf") {
        materialPath {
            moveTo(20f, 2f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(4f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(20f, 16f); horizontalLineTo(8f); verticalLineTo(4f); horizontalLineToRelative(12f); verticalLineToRelative(12f); close()
            moveTo(4f, 6f); horizontalLineTo(2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(6f); close()
            moveTo(10f, 7f); horizontalLineToRelative(8f); verticalLineToRelative(2f); horizontalLineToRelative(-8f); close()
            moveTo(10f, 11f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineToRelative(-6f); close()
        }
    }.also { _pictureAsPdf = it }
private var _pictureAsPdf: ImageVector? = null

val Icons.Outlined.Print: ImageVector
    get() = _print ?: materialIcon(name = "Outlined.Print") {
        materialPath {
            moveTo(19f, 8f); horizontalLineToRelative(-1f); verticalLineTo(3f); horizontalLineTo(6f); verticalLineToRelative(5f)
            horizontalLineTo(5f); curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f); verticalLineToRelative(6f); horizontalLineToRelative(4f)
            verticalLineToRelative(4f); horizontalLineToRelative(12f); verticalLineToRelative(-4f); horizontalLineToRelative(4f)
            verticalLineToRelative(-6f); curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f); close()
            moveTo(8f, 5f); horizontalLineToRelative(8f); verticalLineToRelative(3f); horizontalLineTo(8f); verticalLineTo(5f); close()
            moveTo(16f, 19f); horizontalLineTo(8f); verticalLineToRelative(-4f); horizontalLineToRelative(8f); verticalLineToRelative(4f); close()
            moveTo(18f, 15f); verticalLineToRelative(-2f); horizontalLineTo(6f); verticalLineToRelative(2f); horizontalLineTo(4f)
            verticalLineToRelative(-4f); curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f); horizontalLineToRelative(14f)
            curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f); verticalLineToRelative(4f); horizontalLineToRelative(-2f); close()
        }
    }.also { _print = it }
private var _print: ImageVector? = null

val Icons.Outlined.ReceiptLong: ImageVector
    get() = _receiptLong ?: materialIcon(name = "Outlined.ReceiptLong") {
        materialPath {
            moveTo(19.5f, 3.5f); lineTo(18f, 2f); lineToRelative(-1.5f, 1.5f); lineTo(15f, 2f); lineToRelative(-1.5f, 1.5f)
            lineTo(12f, 2f); lineToRelative(-1.5f, 1.5f); lineTo(9f, 2f); lineTo(7.5f, 3.5f); lineTo(6f, 2f)
            verticalLineToRelative(14f); horizontalLineTo(3f); verticalLineToRelative(3f); curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
            horizontalLineToRelative(12f); curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f); verticalLineTo(2f); lineTo(19.5f, 3.5f); close()
            moveTo(15f, 20f); horizontalLineTo(6f); curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f); verticalLineToRelative(-1f)
            horizontalLineToRelative(10f); verticalLineTo(20f); close()
            moveTo(19f, 19f); curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f); reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
            verticalLineToRelative(-3f); horizontalLineTo(8f); verticalLineTo(5f); horizontalLineToRelative(11f); verticalLineTo(19f); close()
            moveTo(9f, 7f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineTo(9f); close()
            moveTo(9f, 10f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineTo(9f); close()
        }
    }.also { _receiptLong = it }
private var _receiptLong: ImageVector? = null

val Icons.Outlined.RemoveCircleOutline: ImageVector
    get() = _removeCircleOutline ?: materialIcon(name = "Outlined.RemoveCircleOutline") {
        materialPath {
            moveTo(7f, 11f); verticalLineToRelative(2f); horizontalLineToRelative(10f); verticalLineToRelative(-2f); horizontalLineTo(7f); close()
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f); reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f); reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.59f, 8f, 8f); reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f); close()
        }
    }.also { _removeCircleOutline = it }
private var _removeCircleOutline: ImageVector? = null

val Icons.Outlined.Restore: ImageVector
    get() = Icons.Outlined.History

val Icons.Outlined.SaveAlt: ImageVector
    get() = _saveAlt ?: materialIcon(name = "Outlined.SaveAlt") {
        materialPath {
            moveTo(19f, 12f); verticalLineToRelative(7f); horizontalLineTo(5f); verticalLineToRelative(-7f); horizontalLineTo(3f)
            verticalLineToRelative(7f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-7f); horizontalLineToRelative(-2f); close()
            moveTo(13f, 12.67f); lineToRelative(2.59f, -2.58f); lineTo(17f, 11.5f); lineToRelative(-5f, 5f)
            lineToRelative(-5f, -5f); lineToRelative(1.41f, -1.41f); lineTo(11f, 12.67f); verticalLineTo(3f); horizontalLineToRelative(2f); close()
        }
    }.also { _saveAlt = it }
private var _saveAlt: ImageVector? = null

val Icons.Outlined.Schedule: ImageVector
    get() = _schedule ?: materialIcon(name = "Outlined.Schedule") {
        materialPath {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.58f, 8f, 8f); reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
            moveTo(12.5f, 7f); horizontalLineTo(11f); verticalLineToRelative(6f); lineToRelative(5.25f, 3.15f)
            lineToRelative(0.75f, -1.23f); lineToRelative(-4.5f, -2.67f); close()
        }
    }.also { _schedule = it }
private var _schedule: ImageVector? = null

val Icons.Outlined.Shield: ImageVector
    get() = _shield ?: materialIcon(name = "Outlined.Shield") {
        materialPath {
            moveTo(12f, 2f); lineTo(4f, 5f); verticalLineToRelative(6.09f)
            curveToRelative(0f, 5.05f, 3.41f, 9.76f, 8f, 10.91f); curveToRelative(4.59f, -1.15f, 8f, -5.86f, 8f, -10.91f)
            verticalLineTo(5f); lineTo(12f, 2f); close()
            moveTo(18f, 11.09f); curveToRelative(0f, 4f, -2.55f, 7.7f, -6f, 8.83f); curveToRelative(-3.45f, -1.13f, -6f, -4.82f, -6f, -8.83f)
            verticalLineTo(6.31f); lineToRelative(6f, -2.12f); lineToRelative(6f, 2.12f); verticalLineTo(11.09f); close()
        }
    }.also { _shield = it }
private var _shield: ImageVector? = null

val Icons.Outlined.SwapHoriz: ImageVector
    get() = _swapHoriz ?: materialIcon(name = "Outlined.SwapHoriz") {
        materialPath {
            moveTo(6.99f, 11f); lineTo(3f, 15f); lineToRelative(3.99f, 4f); verticalLineToRelative(-3f); horizontalLineTo(14f)
            verticalLineToRelative(-2f); horizontalLineTo(6.99f); verticalLineToRelative(-3f); close()
            moveTo(21f, 9f); lineToRelative(-3.99f, -4f); verticalLineToRelative(3f); horizontalLineTo(10f)
            verticalLineToRelative(2f); horizontalLineToRelative(7.01f); verticalLineToRelative(3f); lineTo(21f, 9f); close()
        }
    }.also { _swapHoriz = it }
private var _swapHoriz: ImageVector? = null

val Icons.Outlined.TableChart: ImageVector
    get() = _tableChart ?: materialIcon(name = "Outlined.TableChart") {
        materialPath {
            moveTo(20f, 3f); horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(15f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(20f, 5f); verticalLineToRelative(3f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(15f); close()
            moveTo(15f, 19f); horizontalLineToRelative(-5f); verticalLineToRelative(-9f); horizontalLineToRelative(5f); verticalLineToRelative(9f); close()
            moveTo(5f, 10f); horizontalLineToRelative(3f); verticalLineToRelative(9f); horizontalLineTo(5f); verticalLineToRelative(-9f); close()
            moveTo(17f, 19f); verticalLineToRelative(-9f); horizontalLineToRelative(3f); verticalLineToRelative(9f); horizontalLineToRelative(-3f); close()
        }
    }.also { _tableChart = it }
private var _tableChart: ImageVector? = null

val Icons.Outlined.Tv: ImageVector
    get() = _tv ?: materialIcon(name = "Outlined.Tv") {
        materialPath {
            moveTo(21f, 3f); horizontalLineTo(3f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(5f); verticalLineToRelative(2f); horizontalLineToRelative(8f)
            verticalLineToRelative(-2f); horizontalLineToRelative(5f); curveToRelative(1.1f, 0f, 1.99f, -0.9f, 1.99f, -2f)
            lineTo(23f, 5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(21f, 17f); horizontalLineTo(3f); verticalLineTo(5f); horizontalLineToRelative(18f); verticalLineToRelative(12f); close()
        }
    }.also { _tv = it }
private var _tv: ImageVector? = null

val Icons.Outlined.Verified: ImageVector
    get() = _verified ?: materialIcon(name = "Outlined.Verified") {
        materialPath {
            moveTo(23f, 12f); lineToRelative(-2.44f, -2.79f); lineToRelative(0.34f, -3.69f); lineToRelative(-3.61f, -0.82f)
            lineTo(15.4f, 1.5f); lineTo(12f, 2.96f); lineTo(8.6f, 1.5f); lineTo(6.71f, 4.69f); lineTo(3.1f, 5.5f)
            lineTo(3.44f, 9.2f); lineTo(1f, 12f); lineToRelative(2.44f, 2.79f); lineToRelative(-0.34f, 3.7f); lineToRelative(3.61f, 0.82f)
            lineTo(8.6f, 22.5f); lineToRelative(3.4f, -1.47f); lineToRelative(3.4f, 1.46f); lineToRelative(1.89f, -3.19f)
            lineToRelative(3.61f, -0.82f); lineToRelative(-0.34f, -3.69f); lineTo(23f, 12f); close()
            moveTo(10.09f, 16.72f); lineToRelative(-3.8f, -3.81f); lineToRelative(1.48f, -1.48f); lineToRelative(2.32f, 2.33f)
            lineToRelative(5.85f, -5.87f); lineToRelative(1.48f, 1.48f); lineTo(10.09f, 16.72f); close()
        }
    }.also { _verified = it }
private var _verified: ImageVector? = null

val Icons.Outlined.Visibility: ImageVector
    get() = _visibility ?: materialIcon(name = "Outlined.Visibility") {
        materialPath {
            moveTo(12f, 6f); curveToRelative(3.79f, 0f, 7.17f, 2.13f, 8.82f, 5.5f); curveTo(19.17f, 14.87f, 15.79f, 17f, 12f, 17f)
            reflectiveCurveToRelative(-7.17f, -2.13f, -8.82f, -5.5f); curveTo(4.83f, 8.13f, 8.21f, 6f, 12f, 6f)
            moveTo(12f, 4f); curveTo(7f, 4f, 2.73f, 7.11f, 1f, 11.5f); curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
            reflectiveCurveToRelative(9.27f, -3.11f, 11f, -7.5f); curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f); close()
            moveTo(12f, 9f); curveToRelative(1.38f, 0f, 2.5f, 1.12f, 2.5f, 2.5f); reflectiveCurveTo(13.38f, 14f, 12f, 14f)
            reflectiveCurveToRelative(-2.5f, -1.12f, -2.5f, -2.5f); reflectiveCurveTo(10.62f, 9f, 12f, 9f)
            moveTo(12f, 7f); curveToRelative(-2.48f, 0f, -4.5f, 2.02f, -4.5f, 4.5f); reflectiveCurveTo(9.52f, 16f, 12f, 16f)
            reflectiveCurveToRelative(4.5f, -2.02f, 4.5f, -4.5f); reflectiveCurveTo(14.48f, 7f, 12f, 7f); close()
        }
    }.also { _visibility = it }
private var _visibility: ImageVector? = null

val Icons.Outlined.VisibilityOff: ImageVector
    get() = _visibilityOff ?: materialIcon(name = "Outlined.VisibilityOff") {
        materialPath {
            moveTo(12f, 6f); curveToRelative(3.79f, 0f, 7.17f, 2.13f, 8.82f, 5.5f)
            curveToRelative(-0.59f, 1.22f, -1.42f, 2.27f, -2.41f, 3.12f); lineToRelative(1.41f, 1.41f)
            curveToRelative(1.39f, -1.23f, 2.49f, -2.77f, 3.18f, -4.53f); curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f)
            curveToRelative(-1.27f, 0f, -2.49f, 0.2f, -3.64f, 0.57f); lineToRelative(1.65f, 1.65f)
            curveTo(10.66f, 6.09f, 11.32f, 6f, 12f, 6f); close()
            moveTo(2.01f, 3.87f); lineToRelative(2.68f, 2.68f); curveTo(3.06f, 7.83f, 1.77f, 9.53f, 1f, 11.5f)
            curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f); curveToRelative(1.52f, 0f, 2.98f, -0.29f, 4.32f, -0.82f)
            lineToRelative(3.42f, 3.42f); lineToRelative(1.41f, -1.41f); lineTo(3.42f, 2.45f); lineTo(2.01f, 3.87f); close()
            moveTo(12f, 17f); curveToRelative(-3.79f, 0f, -7.17f, -2.13f, -8.82f, -5.5f)
            curveToRelative(0.64f, -1.32f, 1.56f, -2.44f, 2.66f, -3.33f); lineToRelative(1.91f, 1.91f)
            curveToRelative(-0.15f, 0.45f, -0.25f, 0.92f, -0.25f, 1.42f); curveToRelative(0f, 2.48f, 2.02f, 4.5f, 4.5f, 4.5f)
            curveToRelative(0.5f, 0f, 0.97f, -0.1f, 1.42f, -0.25f); lineToRelative(1.07f, 1.07f)
            curveTo(13.7f, 16.93f, 12.86f, 17f, 12f, 17f); close()
        }
    }.also { _visibilityOff = it }
private var _visibilityOff: ImageVector? = null

val Icons.Outlined.VolunteerActivism: ImageVector
    get() = _volunteerActivism ?: materialIcon(name = "Outlined.VolunteerActivism") {
        materialPath {
            moveTo(16f, 13f); curveToRelative(3.09f, -2.81f, 6f, -5.44f, 6f, -7.7f); curveTo(22f, 3.45f, 20.55f, 2f, 18.7f, 2f)
            curveToRelative(-1.04f, 0f, -2.05f, 0.49f, -2.7f, 1.25f); curveTo(15.34f, 2.49f, 14.34f, 2f, 13.3f, 2f)
            curveTo(11.45f, 2f, 10f, 3.45f, 10f, 5.3f); curveTo(10f, 7.56f, 12.91f, 10.19f, 16f, 13f); close()
            moveTo(13.3f, 4f); curveToRelative(0.44f, 0f, 0.89f, 0.21f, 1.18f, 0.55f); lineTo(16f, 6.34f)
            lineToRelative(1.52f, -1.79f); curveTo(17.81f, 4.21f, 18.26f, 4f, 18.7f, 4f)
            curveTo(19.44f, 4f, 20f, 4.56f, 20f, 5.3f); curveToRelative(0f, 1.12f, -2.04f, 3.17f, -4f, 4.99f)
            curveToRelative(-1.96f, -1.82f, -4f, -3.88f, -4f, -4.99f); curveTo(12f, 4.56f, 12.56f, 4f, 13.3f, 4f); close()
            moveTo(19f, 16f); horizontalLineToRelative(-2f); curveToRelative(0f, -1.2f, -0.75f, -2.28f, -1.87f, -2.7f)
            lineTo(8.97f, 11f); horizontalLineTo(1f); verticalLineToRelative(11f); horizontalLineToRelative(6f); verticalLineToRelative(-1.44f)
            lineToRelative(7f, 1.94f); lineToRelative(8f, -2.5f); verticalLineToRelative(-1f)
            curveTo(22f, 17.34f, 20.66f, 16f, 19f, 16f); close()
            moveTo(3f, 20f); verticalLineToRelative(-7f); horizontalLineToRelative(2f); verticalLineToRelative(7f); horizontalLineTo(3f); close()
            moveTo(13.97f, 20.41f); lineTo(7f, 18.48f); verticalLineTo(13f); horizontalLineToRelative(1.61f); lineToRelative(5.82f, 2.17f)
            curveTo(14.77f, 15.3f, 15f, 15.63f, 15f, 16f); curveToRelative(0f, 0f, -1.99f, -0.05f, -2.3f, -0.15f)
            lineToRelative(-2.38f, -0.79f); lineToRelative(-0.63f, 1.9f); lineToRelative(2.38f, 0.79f)
            curveToRelative(0.51f, 0.17f, 1.04f, 0.26f, 1.58f, 0.26f); horizontalLineTo(19f)
            curveToRelative(0.39f, 0f, 0.74f, 0.23f, 0.9f, 0.56f); lineTo(13.97f, 20.41f); close()
        }
    }.also { _volunteerActivism = it }
private var _volunteerActivism: ImageVector? = null
