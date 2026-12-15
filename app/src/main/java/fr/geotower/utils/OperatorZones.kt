package fr.geotower.utils

import fr.geotower.R

enum class OverseasZoneId {
    GUADELOUPE,
    MARTINIQUE,
    GUYANE,
    SAINT_MARTIN_BARTHELEMY,
    REUNION,
    MAYOTTE,
    SAINT_PIERRE_MIQUELON,
    NOUVELLE_CALEDONIE,
    POLYNESIE_FRANCAISE,
    WALLIS_FUTUNA
}

data class OverseasTerritoryZone(
    val id: OverseasZoneId,
    val labelResId: Int,
    val operatorKeys: List<String>,
    val latRange: ClosedFloatingPointRange<Double>,
    val lonRange: ClosedFloatingPointRange<Double>
) {
    fun contains(lat: Double, lon: Double): Boolean = lat in latRange && lon in lonRange

    fun operators(): List<OperatorColorSpec> = operatorKeys.mapNotNull { OperatorColors.specForKey(it) }
}

data class OverseasOperatorGroup(
    val labelResId: Int,
    val operatorKeys: List<String>
) {
    fun operators(): List<OperatorColorSpec> = operatorKeys.mapNotNull { OperatorColors.specForKey(it) }
}

/**
 * Découpage géographique des territoires d'outre-mer français et des opérateurs mobiles
 * effectivement présents sur chacun d'eux. Permet d'adapter les filtres de la carte à l'île
 * ou la zone affichée, et d'organiser la liste complète d'outre-mer par secteur géographique.
 */
object OperatorZones {

    val overseasTerritories: List<OverseasTerritoryZone> = listOf(
        OverseasTerritoryZone(
            id = OverseasZoneId.SAINT_MARTIN_BARTHELEMY,
            labelResId = R.string.operator_zone_saint_martin_barthelemy,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY,
                OperatorColors.DAUPHIN_TELECOM_KEY,
                OperatorColors.UTS_CARAIBE_KEY
            ),
            latRange = 17.4..18.5,
            lonRange = -63.6..-62.4
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.GUADELOUPE,
            labelResId = R.string.operator_zone_guadeloupe,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY
            ),
            latRange = 15.4..17.3,
            lonRange = -62.4..-60.5
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.MARTINIQUE,
            labelResId = R.string.operator_zone_martinique,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY
            ),
            latRange = 13.8..15.3,
            lonRange = -62.0..-60.2
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.GUYANE,
            labelResId = R.string.operator_zone_guyane,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY
            ),
            latRange = 1.5..6.8,
            lonRange = -55.5..-50.8
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.REUNION,
            labelResId = R.string.operator_zone_reunion,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.SRR_KEY,
                OperatorColors.TELCO_OI_KEY,
                OperatorColors.ZEOP_KEY
            ),
            latRange = -22.2..-20.2,
            lonRange = 54.5..56.5
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.MAYOTTE,
            labelResId = R.string.operator_zone_mayotte,
            operatorKeys = listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.SRR_KEY,
                OperatorColors.TELCO_OI_KEY,
                OperatorColors.MAORE_MOBILE_KEY
            ),
            latRange = -13.6..-12.0,
            lonRange = 44.3..46.0
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.SAINT_PIERRE_MIQUELON,
            labelResId = R.string.operator_zone_saint_pierre_miquelon,
            operatorKeys = listOf(
                OperatorColors.SPM_TELECOM_KEY,
                OperatorColors.GLOBALTEL_KEY
            ),
            latRange = 46.2..47.6,
            lonRange = -57.2..-55.5
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.NOUVELLE_CALEDONIE,
            labelResId = R.string.operator_zone_nouvelle_caledonie,
            operatorKeys = listOf(
                OperatorColors.OPT_NC_KEY
            ),
            latRange = -23.5..-18.5,
            lonRange = 162.5..169.0
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.POLYNESIE_FRANCAISE,
            labelResId = R.string.operator_zone_polynesie,
            operatorKeys = listOf(
                OperatorColors.ONATI_KEY,
                OperatorColors.PMT_VODAFONE_KEY,
                OperatorColors.VITI_KEY
            ),
            latRange = -29.0..-6.5,
            lonRange = -156.5..-133.0
        ),
        OverseasTerritoryZone(
            id = OverseasZoneId.WALLIS_FUTUNA,
            labelResId = R.string.operator_zone_wallis_futuna,
            operatorKeys = listOf(
                OperatorColors.SPT_KEY
            ),
            latRange = -15.0..-12.5,
            lonRange = -179.0..-175.5
        )
    )

    /**
     * Regroupement sans doublon des 16 opérateurs d'outre-mer pour l'accordéon général.
     */
    val overseasGroups: List<OverseasOperatorGroup> = listOf(
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_antilles_guyane,
            operatorKeys = listOf(
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY,
                OperatorColors.DAUPHIN_TELECOM_KEY,
                OperatorColors.UTS_CARAIBE_KEY
            )
        ),
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_reunion_mayotte,
            operatorKeys = listOf(
                OperatorColors.SRR_KEY,
                OperatorColors.TELCO_OI_KEY,
                OperatorColors.ZEOP_KEY,
                OperatorColors.MAORE_MOBILE_KEY
            )
        ),
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_saint_pierre_miquelon,
            operatorKeys = listOf(
                OperatorColors.SPM_TELECOM_KEY,
                OperatorColors.GLOBALTEL_KEY
            )
        ),
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_nouvelle_caledonie,
            operatorKeys = listOf(
                OperatorColors.OPT_NC_KEY
            )
        ),
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_polynesie,
            operatorKeys = listOf(
                OperatorColors.ONATI_KEY,
                OperatorColors.PMT_VODAFONE_KEY,
                OperatorColors.VITI_KEY
            )
        ),
        OverseasOperatorGroup(
            labelResId = R.string.operator_zone_wallis_futuna,
            operatorKeys = listOf(
                OperatorColors.SPT_KEY
            )
        )
    )

    fun detectOverseasZone(lat: Double?, lon: Double?): OverseasTerritoryZone? {
        if (lat == null || lon == null || !lat.isFinite() || !lon.isFinite()) return null
        return overseasTerritories.firstOrNull { it.contains(lat, lon) }
    }
}
