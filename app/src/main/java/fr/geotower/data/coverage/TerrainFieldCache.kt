package fr.geotower.data.coverage

/**
 * Cache LRU en mémoire des grilles terrain ([TerrainField]) déjà chargées.
 *
 * Changer de fréquence, de tilt ou rouvrir un site récent réutilise le champ terrain
 * sans relancer les appels réseau IGN / BD TOPO.
 */
class TerrainFieldCache(private val maxEntries: Int = DEFAULT_MAX_ENTRIES) {

    data class Key(
        val siteLat: Double,
        val siteLon: Double,
        val maxRadiusM: Double,
        val angularStepDeg: Double,
        val sampleStepM: Double,
        val includeObstacles: Boolean
    )

    private val entries = object : LinkedHashMap<Key, TerrainField>(maxEntries + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, TerrainField>?): Boolean {
            return size > maxEntries
        }
    }

    @Synchronized
    fun get(key: Key): TerrainField? = entries[key]

    @Synchronized
    fun put(key: Key, field: TerrainField) {
        if (maxEntries <= 0) return
        entries[key] = field
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    companion object {
        private const val DEFAULT_MAX_ENTRIES = 8
        val shared = TerrainFieldCache()
    }
}
