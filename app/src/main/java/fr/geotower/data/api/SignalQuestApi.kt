package fr.geotower.data.api

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class SqPhotosResponse(
    val data: List<SqPhotoData>
)

data class SqPhotoData(
    val imageUrl: String,
    val authorName: String?,
    val uploadedAt: String?,
    val operator: String? = null,
    val publicMetadata: Map<String, Any?>? = null,
    val id: String? = null,
    val thumbnailUrl: String? = null,
    val approved: Boolean? = null
)

data class SqPhotoUploadResponse(
    val data: SqPhotoUploadData?
)

data class SqUploadTokenResponse(
    val token: String?,
    val expiresAt: Long?
)

data class SqPhotoUploadData(
    val id: String?,
    val siteId: String?,
    val imageUrl: String?,
    val thumbnailUrl: String?,
    val operator: String?,
    val authorName: String?,
    val uploadedAt: String?,
    val approved: Boolean?
)

/**
 * Signalement d'une photo. `reason` doit valoir une des constantes de [SignalQuestPhotoReportReasons] :
 * SignalQuest refuse tout autre motif en 400.
 */
data class SqPhotoReportRequest(
    val reason: String,
    val description: String? = null
)

data class SqPhotoReportResponse(
    val data: SqPhotoReportData? = null,
    val requestId: String? = null
)

data class SqPhotoReportData(
    val reportId: String? = null,
    val photoId: String? = null,
    val siteId: String? = null,
    val reason: String? = null,
    val description: String? = null,
    val status: String? = null,
    val createdAt: String? = null
)

/** Motifs acceptés par SignalQuest, dans l'ordre d'affichage retenu pour la feuille de signalement. */
object SignalQuestPhotoReportReasons {
    const val WRONG_LOCATION = "wrong-location"
    const val QUALITY = "quality"
    const val INAPPROPRIATE = "inappropriate"
    const val COPYRIGHT = "copyright"
    const val SPAM = "spam"
    const val OTHER = "other"

    /** Longueur maximale du champ libre, imposée par l'API. */
    const val MAX_DESCRIPTION_LENGTH = 2000

    val ordered = listOf(WRONG_LOCATION, QUALITY, INAPPROPRIATE, COPYRIGHT, SPAM, OTHER)
}

data class SqSpeedtestsResponse(
    val data: List<SqSpeedtestData> = emptyList(),
    val meta: SqSpeedtestsMeta? = null,
    val requestId: String? = null
)

data class SqCoveragePointsResponse(
    val data: List<SqCoveragePointData> = emptyList(),
    val meta: SqCoveragePointsMeta? = null,
    val requestId: String? = null
)

data class SqSpeedtestData(
    val id: String? = null,
    val coordinates: SqCoordinates? = null,
    val downloadSpeed: Float? = null,
    val averageSpeed: Float? = null,
    val maxSpeed: Float? = null,
    val uploadSpeed: Float? = null,
    val ping: Float? = null,
    val timestamp: String? = null,
    val mcc: Int? = null,
    val mnc: Int? = null,
    val mobileOperator: String? = null,
    val networkType: String? = null,
    val connectionType: String? = null,
    val deviceType: String? = null,
    val radio: SqSpeedtestRadio? = null
)

data class SqCoveragePointData(
    val id: String? = null,
    val timestamp: String? = null,
    val coordinates: SqCoordinates? = null,
    val signalStrength: Float? = null,
    val rsrq: Float? = null,
    val snr: Float? = null,
    val technology: String? = null,
    val networkType: String? = null,
    val mobileOperator: String? = null,
    val mcc: Int? = null,
    val mnc: Int? = null,
    val radio: SqCoverageRadio? = null
)

data class SqCoordinates(
    val lat: Double? = null,
    val lng: Double? = null
)

data class SqSpeedtestRadio(
    val enb: String? = null,
    val gnb: String? = null,
    val cellId: String? = null,
    val pci: Int? = null,
    val rsrp: Float? = null,
    val rsrq: Float? = null,
    val snr: Float? = null
)

data class SqCoverageRadio(
    val enb: String? = null,
    val gnb: String? = null,
    val cellId: String? = null,
    val pci: Int? = null
)

data class SqSpeedtestsMeta(
    val total: Int? = null,
    val limit: Int? = null,
    val offset: Int? = null,
    val bestOnly: Boolean? = null,
    val market: String? = null,
    val operator: String? = null
)

data class SqCoveragePointsMeta(
    val limit: Int? = null,
    val returned: Int? = null,
    val market: String? = null,
    val operator: String? = null,
    val technology: String? = null
)

interface SignalQuestApiService {
    @GET("api/v2/signalquest/sites/{siteId}/photos")
    suspend fun getSitePhotos(
        @Path("siteId") siteId: String,
        @Query("operator") operator: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): retrofit2.Response<SqPhotosResponse>

    @Multipart
    @POST("api/v2/signalquest/sites/{siteId}/photos")
    suspend fun uploadSitePhoto(
        @Path("siteId") siteId: String,
        @Header("X-GeoTower-Upload-Token") uploadToken: String,
        @Part file: MultipartBody.Part,
        @Part("description") description: RequestBody?,
        @Part("operator") operator: RequestBody?,
        @Part("anfrCode") anfrCode: RequestBody?,
        @Part("nationalSiteCode") nationalSiteCode: RequestBody?,
        @Part("sourceCode") sourceCode: RequestBody?,
        @Part("stripExifBeforeUpload") stripExifBeforeUpload: RequestBody,
        @Part("exifMetadata") exifMetadata: RequestBody?
    ): retrofit2.Response<SqPhotoUploadResponse>

    @POST("api/v2/signalquest/photos/{photoId}/report")
    suspend fun reportSitePhoto(
        @Path("photoId") photoId: String,
        @Body body: SqPhotoReportRequest
    ): retrofit2.Response<SqPhotoReportResponse>

    @POST("api/v2/signalquest/upload-token")
    suspend fun createUploadToken(
        @Query("siteId") siteId: String
    ): retrofit2.Response<SqUploadTokenResponse>

    @GET("api/v2/signalquest/speedtests/site")
    suspend fun getSiteSpeedtests(
        @Query("siteId") siteId: String? = null,
        @Query("anfrCode") anfrCode: String? = null,
        @Query("nationalSiteCode") nationalSiteCode: String? = null,
        @Query("sourceCode") sourceCode: String? = null,
        @Query("enb") enb: String? = null,
        @Query("operator") operator: String? = null,
        @Query("mcc") mcc: Int? = null,
        @Query("mnc") mnc: Int? = null,
        @Query("market") market: String = "FR",
        @Query("bestOnly") bestOnly: Boolean = true,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): retrofit2.Response<SqSpeedtestsResponse>

    @GET("api/v2/signalquest/coverage/points")
    suspend fun getCoveragePoints(
        @Query("market") market: String = "FR",
        @Query("operator") operator: String? = null,
        @Query("technology") technology: String? = null,
        @Query("north") north: Double? = null,
        @Query("south") south: Double? = null,
        @Query("east") east: Double? = null,
        @Query("west") west: Double? = null,
        @Query("days") days: Int? = null,
        @Query("limit") limit: Int? = null
    ): retrofit2.Response<SqCoveragePointsResponse>
}

object SignalQuestClient {
    private val client: OkHttpClient by lazy {
        RetrofitClient.currentClient.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("X-GeoTower-Client", "android")
                    .header("User-Agent", "GeoTower-Android")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val api: SignalQuestApiService by lazy {
        Retrofit.Builder()
            .baseUrl(RetrofitClient.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SignalQuestApiService::class.java)
    }
}

const val SIGNALQUEST_SITE_PHOTOS_PAGE_LIMIT = 100

/**
 * Récupère toutes les photos publiées d'un site SignalQuest en paginant par tranches de
 * [pageLimit] (le proxy applique une limite par défaut de 25 et plafonne `limit` à 100).
 *
 * S'arrête dès qu'une page est incomplète, échoue, ou n'ajoute aucune photo nouvelle (évite toute
 * boucle infinie si le serveur ignore `offset`).
 */
suspend fun SignalQuestApiService.getAllSitePhotos(
    siteId: String,
    operator: String? = null,
    pageLimit: Int = SIGNALQUEST_SITE_PHOTOS_PAGE_LIMIT
): List<SqPhotoData> {
    val limit = pageLimit.coerceIn(1, SIGNALQUEST_SITE_PHOTOS_PAGE_LIMIT)
    val results = mutableListOf<SqPhotoData>()
    val seenKeys = HashSet<String>()
    var offset = 0

    while (true) {
        val response = getSitePhotos(
            siteId = siteId,
            operator = operator,
            limit = limit,
            offset = offset
        )
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            break
        }
        val page = response.body()?.data.orEmpty()
        if (page.isEmpty()) break

        var addedCount = 0
        for (photo in page) {
            val key = photo.id?.takeIf { it.isNotBlank() } ?: photo.imageUrl
            if (seenKeys.add(key)) {
                results.add(photo)
                addedCount++
            }
        }

        if (addedCount == 0 || page.size < limit) break
        offset += page.size
    }

    return results
}
