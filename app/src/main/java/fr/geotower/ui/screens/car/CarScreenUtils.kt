package fr.geotower.ui.screens.car

import android.Manifest
import android.content.Context
import android.location.Location
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import fr.geotower.R
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.formatSiteDistanceMeters
import java.util.Locale

internal const val CAR_LOG_TAG = "GeoTowerCar"

/**
 * Permissions de localisation de premier plan pour les écrans voiture.
 * Android 12+ demande de fournir FINE et COARSE dans la même requête pour laisser l'utilisateur
 * choisir la précision. ACCESS_BACKGROUND_LOCATION ne fait volontairement pas partie de cette
 * liste : aucun écran Android Auto n'en a besoin.
 */
internal val CAR_LOCATION_PERMISSIONS = listOf(
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.ACCESS_FINE_LOCATION
)

/** Un template ne doit pas dépasser la largeur d'un écran de voiture, message d'erreur compris. */
private const val CAR_ERROR_DETAIL_MAX_CHARS = 240

internal fun carLog(message: String) = AppFileLog.i(CAR_LOG_TAG, message)

/**
 * Une exception levée dans `onGetTemplate` n'atteint jamais l'app : l'hôte Android Auto l'avale et
 * affiche son écran générique « a rencontré une erreur inattendue », sans rien laisser derrière.
 * On l'attrape donc ici pour l'écrire dans [AppFileLog] et la montrer telle quelle sur l'écran de
 * la voiture, ce qui rend le diagnostic possible sans PC branché.
 */
internal fun carTemplateOrError(
    carContext: CarContext,
    where: String,
    block: () -> Template
): Template {
    return try {
        block()
    } catch (error: Throwable) {
        AppFileLog.e(CAR_LOG_TAG, "Echec du rendu de $where", error)
        carErrorTemplate(carContext, where, error)
    }
}

internal fun carErrorTemplate(carContext: CarContext, where: String, error: Throwable): Template {
    val detail = buildString {
        append(error.javaClass.simpleName)
        error.message?.takeIf { it.isNotBlank() }?.let { append(" : ").append(it) }
    }.take(CAR_ERROR_DETAIL_MAX_CHARS)
    return MessageTemplate.Builder(carContext.getString(R.string.car_error_detail, where, detail))
        .setTitle(carContext.getString(R.string.car_error_title))
        .setHeaderAction(Action.APP_ICON)
        .build()
}

/**
 * Action d'en-tête d'un écran qui peut se retrouver à la racine comme empilé.
 *
 * Un `Action.BACK` posé sur la racine affiche une flèche retour qui ferme l'app — l'hôte n'a rien
 * derrière où revenir. L'icône de l'app est la convention voiture pour un écran racine.
 */
internal fun Screen.carHeaderAction(): Action =
    if (screenManager.stackSize <= 1) Action.APP_ICON else Action.BACK

internal fun formatCarDistance(distanceMeters: Float): String {
    return formatSiteDistanceMeters(distanceMeters.toDouble())
}

internal fun hasSignificantCarSiteChanges(
    previous: List<CarSiteListItem>,
    updated: List<CarSiteListItem>,
    limit: Int = 6
): Boolean {
    val prevTop = previous.take(limit)
    val nextTop = updated.take(limit)
    if (prevTop.size != nextTop.size) return true
    val prevFirst = prevTop.firstOrNull()
    val nextFirst = nextTop.firstOrNull()
    if (prevFirst != null && nextFirst != null) {
        val userMovedMeters = calculateCarDistance(
            prevFirst.userLatitude,
            prevFirst.userLongitude,
            nextFirst.userLatitude,
            nextFirst.userLongitude
        )
        if (userMovedMeters >= 10f) return true
    }
    for (i in prevTop.indices) {
        val oldItem = prevTop[i]
        val newItem = nextTop[i]
        if (oldItem.idAnfr != newItem.idAnfr) return true
        if (kotlin.math.abs(oldItem.distanceMeters - newItem.distanceMeters) >= 20f) return true
    }
    return false
}

internal fun hasSignificantCarListChanges(
    previous: List<CarSiteListItem>,
    updated: List<CarSiteListItem>,
    limit: Int = 6
): Boolean {
    val prevTop = previous.take(limit)
    val nextTop = updated.take(limit)
    if (prevTop.size != nextTop.size) return true
    for (i in prevTop.indices) {
        val oldItem = prevTop[i]
        val newItem = nextTop[i]
        if (oldItem.idAnfr != newItem.idAnfr) return true
        if (kotlin.math.abs(oldItem.distanceMeters - newItem.distanceMeters) >= 20f) return true
    }
    return false
}

/**
 * Hiérarchie commune aux lignes « proximité » du téléphone et d'Android Auto : adresse, nature
 * du support, puis code postal/commune. Les informations complémentaires restent dans la fiche
 * du site afin de ne pas transformer une ligne de conduite en paragraphe illisible.
 */
internal fun carSiteDescriptionLine(site: CarSiteListItem): String {
    val supportTypes = site.supportTypes
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" • ")
    return listOf(supportTypes, site.subtitle.trim())
        .filter { it.isNotBlank() }
        .joinToString(" • ")
}

internal fun calculateCarDistance(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double
): Float {
    val result = FloatArray(1)
    Location.distanceBetween(fromLatitude, fromLongitude, toLatitude, toLongitude, result)
    return result[0]
}

internal fun formatCarOperatorName(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    return when (trimmed.uppercase(Locale.ROOT)) {
        "ORANGE" -> "Orange"
        "SFR" -> "SFR"
        "FREE MOBILE", "FREE" -> "Free"
        "BOUYGUES TELECOM", "BOUYGUES" -> "Bouygues Telecom"
        else -> trimmed.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
    }
}

internal fun isAutomotiveDevice(carContext: CarContext): Boolean {
    return carContext.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_AUTOMOTIVE)
}

internal fun shouldShowContinueOnPhone(carContext: CarContext): Boolean {
    return !isAutomotiveDevice(carContext) && !CarDrivingState.isMoving
}

internal fun buildContinueOnPhoneAction(
    carContext: CarContext,
    site: CarSiteListItem,
    iconOnly: Boolean = false
): Action {
    val builder = Action.Builder()
        .setIcon(
            androidx.car.app.model.CarIcon.Builder(
                androidx.core.graphics.drawable.IconCompat.createWithResource(carContext, R.drawable.ic_car_phone)
            ).build()
        )
        .setOnClickListener(
            androidx.car.app.model.ParkedOnlyOnClickListener.create {
                openSiteOnPhoneFromCar(carContext, site)
            }
        )
    if (!iconOnly) {
        builder.setTitle(carContext.getString(R.string.car_continue_on_phone))
    }
    return builder.build()
}

internal fun openSiteOnPhoneFromCar(carContext: CarContext, site: CarSiteListItem) {
    if (isAutomotiveDevice(carContext)) return
    val supportId = site.supportIds.firstOrNull()?.takeIf(String::isNotBlank)
    val route = if (supportId != null) {
        "support_detail/${android.net.Uri.encode(supportId)}?operator=&fromMap=false"
    } else {
        "site_detail/${android.net.Uri.encode(site.idAnfr)}"
    }
    fr.geotower.services.CarPhoneSyncBridge.requestOpenOnPhone(route)
    val intent = android.content.Intent(carContext, fr.geotower.MainActivity::class.java).apply {
        addFlags(
            android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
        if (supportId != null) {
            putExtra("TARGET_SUPPORT_ID", supportId)
        } else {
            putExtra("TARGET_SITE_ID", site.idAnfr)
        }
    }
    runCatching {
        carContext.applicationContext.startActivity(intent)
    }.onSuccess {
        androidx.car.app.CarToast.makeText(
            carContext,
            carContext.getString(R.string.car_continue_on_phone_toast),
            androidx.car.app.CarToast.LENGTH_SHORT
        ).show()
    }.onFailure {
        AppFileLog.e(CAR_LOG_TAG, "Impossible d'ouvrir la fiche sur le téléphone", it)
    }
}

internal fun LocalisationEntity.operatorSummary(context: Context): String {
    return operateur
        ?.split(Regex("[/,\\-]"))
        ?.map { formatCarOperatorName(it) }
        ?.filter { it.isNotEmpty() }
        ?.distinct()
        ?.joinToString(", ")
        ?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.appstrings_operator_unknown)
}
